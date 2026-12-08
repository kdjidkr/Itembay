package com.itembay.shop.domain.wallet.repository;

import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.entity.WalletTransaction;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    @Query("""
            SELECT wt
            FROM WalletTransaction wt
            WHERE wt.wallet.id = :walletId
              AND CAST(wt.createdAt AS LocalDate) >= :startDate
              AND CAST(wt.createdAt AS LocalDate) <= :endDate
            ORDER BY wt.id DESC
            """)
    Page<WalletTransaction> searchByWallet(
            @Param("walletId") Long walletId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    @Query("""
            SELECT wt
            FROM WalletTransaction wt
            WHERE wt.wallet.id = :walletId
              AND wt.type = :type
              AND CAST(wt.createdAt AS LocalDate) >= :startDate
              AND CAST(wt.createdAt AS LocalDate) <= :endDate
            ORDER BY wt.id DESC
            """)
    Page<WalletTransaction> searchByWalletAndType(
            @Param("walletId") Long walletId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );
}
