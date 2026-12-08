package com.itembay.shop.domain.shop.repository;

import com.itembay.shop.domain.shop.entity.CouponEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponEventRepository extends JpaRepository<CouponEvent, Long> {
}
