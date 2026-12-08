package com.itembay.shop.external.mock;

import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FakePgClient {

    private final MockExternalProperties properties;
    private final Map<String, PgTransactionRecord> approvedLedger = new ConcurrentHashMap<>();

    public PgApproveResponse requestPaymentApproval(String merchantUid, Long memberId, long amount) {
        simulateNetworkLatency(properties.getPg().getMinDelayMs(), properties.getPg().getMaxDelayMs());

        if (shouldFail(properties.getPg().getFailureRate())) {
            log.error("[FakePG] HTTP 500 error during payment approval. merchantUid={}", merchantUid);
            throw new BusinessException(ErrorCode.EXTERNAL_PG_ERROR, "PG사 승인 서버 일시 오류(HTTP 500)");
        }

        String pgTid = "PG_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        PgTransactionRecord record = new PgTransactionRecord(
                pgTid,
                merchantUid,
                memberId,
                amount,
                "APPROVED",
                LocalDateTime.now()
        );
        approvedLedger.put(pgTid, record);
        log.info("[FakePG] Payment approved. pgTid={}, merchantUid={}, amount={}", pgTid, merchantUid, amount);

        return new PgApproveResponse(pgTid, merchantUid, amount, "APPROVED");
    }

    public void cancelApprovedPayment(String pgTid, String reason) {
        simulateNetworkLatency(properties.getPg().getMinDelayMs(), properties.getPg().getMaxDelayMs());
        PgTransactionRecord existing = approvedLedger.get(pgTid);
        if (existing != null) {
            approvedLedger.put(pgTid, new PgTransactionRecord(
                    existing.pgTid(),
                    existing.merchantUid(),
                    existing.memberId(),
                    existing.amount(),
                    "CANCELED",
                    LocalDateTime.now()
            ));
            log.info("[FakePG] Payment canceled. pgTid={}, reason={}", pgTid, reason);
        }
    }

    public boolean isDuplicateWebhookEnabled() {
        return properties.getPg().isDuplicateWebhook();
    }

    public void dispatchWebhook(PgWebhookNotification payload, Consumer<PgWebhookNotification> webhookHandler) {
        if (properties.getPg().isDuplicateWebhook()) {
            log.info("[FakePG] Dispatching webhook callback (retry triggered). pgTid={}", payload.pgTid());
            CompletableFuture<Void> first = CompletableFuture.runAsync(() -> webhookHandler.accept(payload));
            CompletableFuture<Void> duplicate = CompletableFuture.runAsync(() -> webhookHandler.accept(payload));
            CompletableFuture.allOf(first, duplicate).join();
            return;
        }
        webhookHandler.accept(payload);
    }

    public void dispatchWebhookAsync(PgWebhookNotification payload, Consumer<PgWebhookNotification> webhookHandler) {
        CompletableFuture.runAsync(() -> {
            try {
                dispatchWebhook(payload, webhookHandler);
            } catch (Exception e) {
                log.warn("[FakePG] Async webhook callback failed. pgTid={}, message={}",
                        payload.pgTid(), e.getMessage());
            }
        });
    }

    public Map<String, PgTransactionRecord> getApprovedLedger() {
        return Map.copyOf(approvedLedger);
    }

    public void clearLedger() {
        approvedLedger.clear();
    }

    private void simulateNetworkLatency(long minMs, long maxMs) {
        if (maxMs <= 0) {
            return;
        }
        long bound = Math.max(minMs, maxMs);
        long sleepMs = (minMs == bound)
                ? minMs
                : ThreadLocalRandom.current().nextLong(minMs, bound + 1);
        if (sleepMs > 0) {
            try {
                Thread.sleep(sleepMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private boolean shouldFail(double failureRate) {
        if (failureRate <= 0.0) {
            return false;
        }
        if (failureRate >= 1.0) {
            return true;
        }
        return ThreadLocalRandom.current().nextDouble() < failureRate;
    }

    public record PgApproveResponse(
            String pgTid,
            String merchantUid,
            long approvedAmount,
            String status
    ) {
    }

    public record PgWebhookNotification(
            String pgTid,
            String merchantUid,
            long amount,
            String status
    ) {
    }

    public record PgTransactionRecord(
            String pgTid,
            String merchantUid,
            Long memberId,
            long amount,
            String status,
            LocalDateTime processedAt
    ) {
    }
}
