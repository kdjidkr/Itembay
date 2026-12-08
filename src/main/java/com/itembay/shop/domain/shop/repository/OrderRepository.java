package com.itembay.shop.domain.shop.repository;

import com.itembay.shop.domain.shop.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByMemberIdOrderByIdDesc(Long memberId, Pageable pageable);
}
