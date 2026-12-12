package com.itembay.shop.domain.promotion.service;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.promotion.dto.CheckInRequest;
import com.itembay.shop.domain.promotion.dto.CheckInResponse;
import com.itembay.shop.domain.promotion.dto.InvalidateAttendanceRequest;
import com.itembay.shop.domain.promotion.dto.MyPromotionStatusResponse;
import com.itembay.shop.domain.promotion.dto.MyPromotionStatusResponse.AttendanceItem;
import com.itembay.shop.domain.promotion.dto.PromotionBannerResponse;
import com.itembay.shop.domain.promotion.entity.AttendanceRecord;
import com.itembay.shop.domain.promotion.entity.AttendanceStatus;
import com.itembay.shop.domain.promotion.entity.PromotionEvent;
import com.itembay.shop.domain.promotion.entity.PromotionStatus;
import com.itembay.shop.domain.promotion.repository.AttendanceRecordRepository;
import com.itembay.shop.domain.promotion.repository.PromotionEventRepository;
import com.itembay.shop.external.mock.FakeGameMailClient;
import com.itembay.shop.external.mock.FakeGameMailClient.GameMailResponse;
import com.itembay.shop.external.mock.FakeGameMailClient.MailItemPayload;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PromotionService {

    private static final String BANNER_COUNT_KEY_PREFIX = "promo:banner:count:";

    private final PromotionEventRepository promotionEventRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final FakeGameMailClient fakeGameMailClient;
    private final Clock clock;

    @Transactional
    public CheckInResponse checkIn(Long memberId, Long promotionId, CheckInRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        PromotionEvent promotion = promotionEventRepository.findById(promotionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROMOTION_NOT_FOUND));

        LocalDate today = LocalDate.now(clock);
        if (promotion.getStatus() != PromotionStatus.ACTIVE
                || today.isBefore(promotion.getStartDate())
                || today.isAfter(promotion.getEndDate())) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_ACTIVE);
        }

        boolean alreadyCheckedIn = attendanceRecordRepository
                .existsByPromotionIdAndMemberIdAndAttendanceDateAndStatus(
                        promotionId,
                        memberId,
                        today,
                        AttendanceStatus.VALID
                );
        if (alreadyCheckedIn) {
            throw new BusinessException(ErrorCode.ALREADY_CHECKED_IN_TODAY);
        }

        Optional<AttendanceRecord> yesterdayRecord = attendanceRecordRepository
                .findTopByPromotionIdAndMemberIdAndAttendanceDateAndStatusOrderByIdDesc(
                        promotionId,
                        memberId,
                        today.minusDays(1),
                        AttendanceStatus.VALID
                );

        int streakDay = yesterdayRecord
                .map(prev -> prev.getStreakDay() >= 7 ? 1 : prev.getStreakDay() + 1)
                .orElse(1);

        boolean seventhDayBonus = (streakDay == 7);
        String rewardItemCode = seventhDayBonus ? "ITEM_WEB_MILEAGE_1000" : "ITEM_WEB_MILEAGE_100";
        String rewardItemName = seventhDayBonus ? "웹 상점 7일 완주 보너스 마일리지 1,000P" : "웹 상점 일일 출석 마일리지 100P";
        int rewardPoint = seventhDayBonus ? 1000 : 100;

        AttendanceRecord attendance = AttendanceRecord.builder()
                .promotion(promotion)
                .member(member)
                .attendanceDate(today)
                .streakDay(streakDay)
                .rewardItemCode(rewardItemCode)
                .rewardPoint(rewardPoint)
                .build();

        AttendanceRecord saved = attendanceRecordRepository.save(attendance);

        String countKey = bannerCountKey(promotionId);
        stringRedisTemplate.opsForValue().increment(countKey);

        GameMailResponse mailResponse = fakeGameMailClient.sendItemsToMailbox(
                request.gameCharacterId(),
                "[Itembay 출석 이벤트] " + streakDay + "일차 마일리지 보상",
                List.of(new MailItemPayload(rewardItemCode, rewardItemName, 1)),
                "ATT_" + saved.getId()
        );
        saved.attachMailReceipt(mailResponse.mailReceiptId());

        return new CheckInResponse(
                saved.getId(),
                promotionId,
                today,
                streakDay,
                rewardItemCode,
                rewardPoint,
                mailResponse.mailReceiptId()
        );
    }

    @Transactional(readOnly = true)
    public MyPromotionStatusResponse getMyAttendances(Long memberId, Long promotionId) {
        if (!promotionEventRepository.existsById(promotionId)) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_FOUND);
        }

        List<AttendanceRecord> records = attendanceRecordRepository
                .findAllByPromotionIdAndMemberIdOrderByAttendanceDateDesc(promotionId, memberId);

        int currentStreak = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.VALID)
                .findFirst()
                .map(AttendanceRecord::getStreakDay)
                .orElse(0);

        List<AttendanceItem> items = records.stream()
                .map(AttendanceItem::from)
                .toList();

        return new MyPromotionStatusResponse(promotionId, currentStreak, items);
    }

    @Transactional(readOnly = true)
    public PromotionBannerResponse getPromotionBanner(Long promotionId) {
        PromotionEvent promotion = promotionEventRepository.findById(promotionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROMOTION_NOT_FOUND));

        String countKey = bannerCountKey(promotionId);
        String cachedValue = stringRedisTemplate.opsForValue().get(countKey);

        long participantCount;
        if (cachedValue != null) {
            participantCount = Long.parseLong(cachedValue);
        } else {
            participantCount = attendanceRecordRepository.countByPromotionIdAndStatus(
                    promotionId,
                    AttendanceStatus.VALID
            );
            stringRedisTemplate.opsForValue().set(
                    countKey,
                    String.valueOf(participantCount),
                    Duration.ofSeconds(30)
            );
        }

        return new PromotionBannerResponse(
                promotion.getId(),
                promotion.getTitle(),
                promotion.getBannerMessage(),
                promotion.getStartDate(),
                promotion.getEndDate(),
                participantCount
        );
    }

    @Transactional
    public void invalidateAttendance(Long attendanceId, InvalidateAttendanceRequest request) {
        AttendanceRecord record = attendanceRecordRepository.findById(attendanceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ATTENDANCE_NOT_FOUND));

        record.invalidate(request.note());
    }

    public static String bannerCountKey(Long promotionId) {
        return BANNER_COUNT_KEY_PREFIX + promotionId;
    }
}
