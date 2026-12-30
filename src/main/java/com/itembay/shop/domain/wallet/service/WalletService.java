package com.itembay.shop.domain.wallet.service;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.wallet.dto.CashTransferRequest;
import com.itembay.shop.domain.wallet.dto.CashTransferResponse;
import com.itembay.shop.domain.wallet.dto.WalletBalanceResponse;
import com.itembay.shop.domain.wallet.dto.WalletTransactionResponse;
import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.entity.WalletTransaction;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.domain.wallet.repository.WalletTransactionRepository;
import com.itembay.shop.global.common.PageResponse;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final MemberRepository memberRepository;
    private static final long MIN_TRANSFER_AMOUNT = 1_000L;
    private static final long MAX_TRANSFER_AMOUNT = 500_000L;
    private static final long TRANSFER_AMOUNT_UNIT = 100L;

    @Transactional(readOnly = true)
    public WalletBalanceResponse getMyWallet(Long memberId) {
        Wallet wallet = walletRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
        return new WalletBalanceResponse(
                wallet.getId(),
                memberId,
                wallet.getBalance(),
                wallet.getUpdatedAt()
        );
    }

    @Transactional
    public CashTransferResponse transferCash(Long senderMemberId, CashTransferRequest request) {
        Long amount = request.amount();
        if (amount == null || amount <= 0) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER_REQUEST);
        }

        if (amount < MIN_TRANSFER_AMOUNT || amount > MAX_TRANSFER_AMOUNT || amount % TRANSFER_AMOUNT_UNIT != 0) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER_REQUEST, "정책에 어긋나는 캐시 값입니다.");
        }

        if (Objects.equals(senderMemberId, request.receiverMemberId())) {
            throw new BusinessException(ErrorCode.INVALID_TRANSFER_REQUEST, "본인에게는 캐시를 선물할 수 없습니다.");
        }

        Member sender = memberRepository.findById(senderMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        Member receiver = memberRepository.findById(request.receiverMemberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        if (receiver.isWithdrawn()) {
            throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER, "탈퇴한 회원에게는 캐시를 선물할 수 없습니다.");
        }

        String transferRef = "TRF_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        Wallet senderWallet = walletRepository.findByMemberId(sender.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
        senderWallet.deductBalance(amount);
        walletRepository.saveAndFlush(senderWallet);

        Wallet receiverWallet = walletRepository.findByMemberId(receiver.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
        receiverWallet.addBalance(amount);
        walletRepository.saveAndFlush(receiverWallet);

        String noteSuffix = (request.message() != null && !request.message().isBlank())
                ? " (" + request.message() + ")"
                : "";

        walletTransactionRepository.save(WalletTransaction.builder()
                .wallet(senderWallet)
                .type(TransactionType.TRANSFER_OUT)
                .amount(-amount)
                .balanceAfter(senderWallet.getBalance())
                .description(receiver.getGameNickname() + "님에게 캐시 선물" + noteSuffix)
                .referenceId(transferRef)
                .build());

        walletTransactionRepository.save(WalletTransaction.builder()
                .wallet(receiverWallet)
                .type(TransactionType.TRANSFER_IN)
                .amount(amount)
                .balanceAfter(receiverWallet.getBalance())
                .description(sender.getGameNickname() + "님으로부터 캐시 선물 수신" + noteSuffix)
                .referenceId(transferRef)
                .build());

        return new CashTransferResponse(
                sender.getId(),
                receiver.getId(),
                amount,
                senderWallet.getBalance(),
                LocalDateTime.now()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<WalletTransactionResponse> getMyTransactions(
            Long memberId,
            TransactionType type,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        Wallet wallet = walletRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));

        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.of(1970, 1, 1);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.of(2099, 12, 31);
        PageRequest pageable = PageRequest.of(page, size);

        Page<WalletTransaction> txPage = (type == null)
                ? walletTransactionRepository.searchByWallet(wallet.getId(), effectiveStart, effectiveEnd, pageable)
                : walletTransactionRepository.searchByWalletAndType(wallet.getId(), type, effectiveStart, effectiveEnd, pageable);

        return PageResponse.from(txPage.map(WalletTransactionResponse::from));
    }
}
