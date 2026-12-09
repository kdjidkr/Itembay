package com.itembay.shop.domain.shop.entity;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.global.common.BaseTimeEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "orders")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 80)
    private String orderNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "original_amount", nullable = false)
    private long originalAmount;

    @Column(name = "discount_amount", nullable = false)
    private long discountAmount;

    @Column(name = "final_amount", nullable = false)
    private long finalAmount;

    @Column(name = "game_character_id", nullable = false, length = 60)
    private String gameCharacterId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    private DeliveryStatus deliveryStatus;

    @Column(name = "mail_receipt_id", length = 80)
    private String mailReceiptId;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems = new ArrayList<>();

    @Builder
    public Order(
            String orderNo,
            Member member,
            Product product,
            int quantity,
            long originalAmount,
            long discountAmount,
            long finalAmount,
            String gameCharacterId
    ) {
        this.orderNo = orderNo;
        this.member = member;
        this.product = product;
        this.quantity = quantity;
        this.originalAmount = originalAmount;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
        this.gameCharacterId = gameCharacterId;
        this.status = OrderStatus.PAID;
        this.deliveryStatus = DeliveryStatus.PENDING;
    }

    public void addOrderItem(String itemCode, String itemName, int quantity) {
        this.orderItems.add(new OrderItem(this, itemCode, itemName, quantity));
    }

    public void markDelivered(String mailReceiptId) {
        this.mailReceiptId = mailReceiptId;
        this.deliveryStatus = DeliveryStatus.SENT;
    }

    public boolean isOwnedBy(Long memberId) {
        return Objects.equals(this.member.getId(), memberId);
    }
}
