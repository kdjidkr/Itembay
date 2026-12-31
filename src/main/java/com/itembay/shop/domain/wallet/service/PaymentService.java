package com.itembay.shop.domain.wallet.service;

import com.itembay.shop.domain.member.entity.Member;
import com.itembay.shop.domain.member.repository.MemberRepository;
import com.itembay.shop.domain.wallet.dto.ChargePaymentRequest;
import com.itembay.shop.domain.wallet.dto.ChargePaymentResponse;
import com.itembay.shop.domain.wallet.dto.PaymentReceiptResponse;
import com.itembay.shop.domain.wallet.dto.PgWebhookRequest;
import com.itembay.shop.domain.wallet.entity.Payment;
import com.itembay.shop.domain.wallet.entity.PaymentStatus;
import com.itembay.shop.domain.wallet.entity.TransactionType;
import com.itembay.shop.domain.wallet.entity.Wallet;
import com.itembay.shop.domain.wallet.entity.WalletTransaction;
import com.itembay.shop.domain.wallet.repository.PaymentRepository;
import com.itembay.shop.domain.wallet.repository.WalletRepository;
import com.itembay.shop.domain.wallet.repository.WalletTransactionRepository;
import com.itembay.shop.external.mock.FakePgClient;
import com.itembay.shop.external.mock.FakePgClient.PgApproveResponse;
import com.itembay.shop.external.mock.FakePgClient.PgWebhookNotification;
import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final FakePgClient fakePgClient;
    private final ObjectProvider<PaymentService> paymentServiceProvider;

    @Transactional
    public ChargePaymentResponse requestCharge(Long memberId, ChargePaymentRequest request) {
        long amount = request.amount();
        if (amount < 1_000L || amount > 1_000_000L || amount % 1_000L != 0) {
            throw new BusinessException(ErrorCode.INVALID_CHARGE_AMOUNT);
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        String merchantUid = "ORD_CHG_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase();

        PgApproveResponse pgResponse = fakePgClient.requestPaymentApproval(merchantUid, memberId, amount);

        Payment payment = Payment.builder()
                .member(member)
                .merchantUid(merchantUid)
                .amount(amount)
                .paymentMethod(request.paymentMethod())
                .build();
        payment.attachPgTid(pgResponse.pgTid());

        Payment saved = paymentRepository.save(payment);

        if (fakePgClient.isDuplicateWebhookEnabled() && TransactionSynchronizationManager.isSynchronizationActive()) {
            PgWebhookNotification webhookPayload = new PgWebhookNotification(
                    saved.getPgTid(),
                    saved.getMerchantUid(),
                    saved.getAmount(),
                    "PAID"
            );
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    fakePgClient.dispatchWebhookAsync(webhookPayload, payload ->
                            paymentServiceProvider.getObject().handlePgWebhook(new PgWebhookRequest(
                                    payload.pgTid(),
                                    payload.merchantUid(),
                                    payload.amount(),
                                    payload.status()
                            ))
                    );
                }
            });
        }

        return new ChargePaymentResponse(
                saved.getId(),
                saved.getMerchantUid(),
                saved.getPgTid(),
                saved.getAmount(),
                saved.getStatus(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public void handlePgWebhook(PgWebhookRequest request) {
        Payment payment = paymentRepository.findByMerchantUid(request.merchantUid())
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));

        if (payment.getStatus() == PaymentStatus.PAID) {
            log.info("Already processed payment webhook. merchantUid={}", request.merchantUid());
            return;
        }

        if (payment.getAmount() != request.amount()) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }

        if (!"PAID".equalsIgnoreCase(request.status()) && !"APPROVED".equalsIgnoreCase(request.status())) {
            payment.markFailed();
            return;
        }

        payment.markPaid(request.pgTid());

        Wallet wallet = walletRepository.findByMemberId(payment.getMember().getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
        wallet.addBalance(payment.getAmount());

        walletTransactionRepository.save(WalletTransaction.builder()
                .wallet(wallet)
                .type(TransactionType.CHARGE)
                .amount(payment.getAmount())
                .balanceAfter(wallet.getBalance())
                .description("웹 캐시 충전 (" + payment.getPaymentMethod() + ")")
                .referenceId(payment.getMerchantUid())
                .build());
    }

    @Transactional(readOnly = true)
    public PaymentReceiptResponse getReceipt(boolean isAdmin, Long memberId, Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));

        if (!isAdmin && !payment.isOwnedBy(memberId)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }

        Member payer = payment.getMember();
        return new PaymentReceiptResponse(
                payment.getId(),
                payment.getMerchantUid(),
                payment.getPgTid(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getPaidAt(),
                payer.getEmail(),
                payer.getGameNickname(),
                payer.getRefundBankName(),
                payer.getRefundAccountNumber()
        );
    }
}
