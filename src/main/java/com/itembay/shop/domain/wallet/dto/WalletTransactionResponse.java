package com.itembay.shop.domain.wallet.dto;

import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.entity.WalletTransaction;
import java.time.LocalDateTime;

public record WalletTransactionResponse(
        Long transactionId,
        TransactionType type,
        long amount,
        long balanceAfter,
        String description,
        String referenceId,
        LocalDateTime createdAt
) {
    public static WalletTransactionResponse from(WalletTransaction tx) {
        return new WalletTransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getDescription(),
                tx.getReferenceId(),
                tx.getCreatedAt()
        );
    }
}
