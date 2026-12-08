package com.itembay.shop.domain.promotion.repository;

import com.itembay.shop.domain.promotion.entity.AttendanceRecord;
import com.itembay.shop.domain.promotion.entity.AttendanceStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    boolean existsByPromotionIdAndMemberIdAndAttendanceDateAndStatus(
            Long promotionId,
            Long memberId,
            LocalDate attendanceDate,
            AttendanceStatus status
    );

    Optional<AttendanceRecord> findTopByPromotionIdAndMemberIdAndAttendanceDateAndStatusOrderByIdDesc(
            Long promotionId,
            Long memberId,
            LocalDate attendanceDate,
            AttendanceStatus status
    );

    List<AttendanceRecord> findAllByPromotionIdAndMemberIdOrderByAttendanceDateDesc(
            Long promotionId,
            Long memberId
    );

    long countByPromotionIdAndStatus(Long promotionId, AttendanceStatus status);
}
