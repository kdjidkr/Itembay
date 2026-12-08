package com.itembay.shop.domain.promotion.dto;

import com.itembay.shop.domain.promotion.entity.AttendanceRecord;
import com.itembay.shop.domain.promotion.entity.AttendanceStatus;
import java.time.LocalDate;
import java.util.List;

public record MyPromotionStatusResponse(
        Long promotionId,
        int currentStreakDay,
        List<AttendanceItem> records
) {
    public record AttendanceItem(
            Long attendanceId,
            LocalDate attendanceDate,
            int streakDay,
            int rewardPoint,
            AttendanceStatus status,
            String note
    ) {
        public static AttendanceItem from(AttendanceRecord r) {
            return new AttendanceItem(
                    r.getId(),
                    r.getAttendanceDate(),
                    r.getStreakDay(),
                    r.getRewardPoint(),
                    r.getStatus(),
                    r.getNote()
            );
        }
    }
}
