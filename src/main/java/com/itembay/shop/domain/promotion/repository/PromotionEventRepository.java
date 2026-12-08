package com.itembay.shop.domain.promotion.repository;

import com.itembay.shop.domain.promotion.entity.PromotionEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromotionEventRepository extends JpaRepository<PromotionEvent, Long> {
}
