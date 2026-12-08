package com.itembay.shop.external.mock;

import com.itembay.shop.global.error.BusinessException;
import com.itembay.shop.global.error.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FakeGameMailClient {

    private final MockExternalProperties properties;
    private final List<SentMailRecord> sentMails = new CopyOnWriteArrayList<>();

    public GameMailResponse sendItemsToMailbox(
            String gameCharacterId,
            String title,
            List<MailItemPayload> items,
            String referenceKey
    ) {
        simulateNetworkLatency(
                properties.getGameMail().getMinDelayMs(),
                properties.getGameMail().getMaxDelayMs()
        );

        if (shouldFail(properties.getGameMail().getFailureRate())) {
            log.error("[FakeGameMail] HTTP 500 error sending items. character={}, ref={}",
                    gameCharacterId, referenceKey);
            throw new BusinessException(ErrorCode.EXTERNAL_GAME_MAIL_ERROR, "인게임 우편함 서버 응답 오류(HTTP 500)");
        }

        String mailReceiptId = "MAIL_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase();
        SentMailRecord record = new SentMailRecord(
                mailReceiptId,
                gameCharacterId,
                title,
                List.copyOf(items),
                referenceKey,
                LocalDateTime.now()
        );
        sentMails.add(record);
        log.info("[FakeGameMail] Mail delivered. receiptId={}, character={}, itemCount={}, ref={}",
                mailReceiptId, gameCharacterId, items.size(), referenceKey);

        return new GameMailResponse(mailReceiptId, "DELIVERED");
    }

    public List<SentMailRecord> getSentMails() {
        return List.copyOf(sentMails);
    }

    public void clearSentMails() {
        sentMails.clear();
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

    public record MailItemPayload(
            String itemCode,
            String itemName,
            int quantity
    ) {
    }

    public record GameMailResponse(
            String mailReceiptId,
            String status
    ) {
    }

    public record SentMailRecord(
            String mailReceiptId,
            String gameCharacterId,
            String title,
            List<MailItemPayload> items,
            String referenceKey,
            LocalDateTime sentAt
    ) {
    }
}
