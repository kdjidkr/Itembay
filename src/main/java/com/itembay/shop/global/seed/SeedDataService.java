package com.itembay.shop.global.seed;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import com.itembay.shop.global.security.Aes256CryptoConverter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeedDataService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int BATCH_SIZE = 1000;
    private static final String[] CATEGORIES = {
            "SEASON_PASS", "GROWTH_PACK", "COSTUME_PACK", "GACHA_BUNDLE", "STARTER_PACK"
    };

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final Aes256CryptoConverter aes256CryptoConverter;


    @Transactional
    public void seedIfEmpty(int memberCount, int productCount, int transactionCount) {
        Long existingMembers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM members", Long.class);
        if (existingMembers != null && existingMembers >= memberCount) {
            log.info("[SeedData] Existing data detected (members={}). Skipping bulk seed.", existingMembers);
            return;
        }
        seedBulkData(memberCount, productCount, transactionCount);
    }

    @Transactional
    public void seedBulkData(int memberCount, int productCount, int transactionCount) {
        long startMs = System.currentTimeMillis();
        log.info("[SeedData] Starting bulk seed: members={}, products={}, transactions={}",
                memberCount, productCount, transactionCount);

        LocalDateTime now = LocalDateTime.now(KST);
        Timestamp nowTs = Timestamp.valueOf(now);
        String defaultPasswordHash = passwordEncoder.encode("password123!");

        long maxMemberIdBefore = queryMaxId("members");
        long maxProductIdBefore = queryMaxId("products");
        long maxOrderIdBefore = queryMaxId("orders");

        seedMembersAndWallets(memberCount, defaultPasswordHash, nowTs, maxMemberIdBefore);
        List<Long> memberIds = jdbcTemplate.queryForList(
                "SELECT id FROM members WHERE id > ? ORDER BY id ASC", Long.class, maxMemberIdBefore);
        List<Long> walletIds = jdbcTemplate.queryForList(
                "SELECT id FROM wallets WHERE member_id > ? ORDER BY member_id ASC", Long.class, maxMemberIdBefore);

        seedProductsAndPackageItems(productCount, nowTs, maxProductIdBefore);
        List<Long> productIds = jdbcTemplate.queryForList(
                "SELECT id FROM products WHERE id > ? ORDER BY id ASC", Long.class, maxProductIdBefore);

        seedCouponsAndPromotion(now);
        Long promotionId = jdbcTemplate.queryForObject(
                "SELECT id FROM promotion_events ORDER BY id DESC LIMIT 1",
                Long.class
        );

        seedOrdersAndTransactions(memberIds, walletIds, productIds, transactionCount, now, maxOrderIdBefore);
        if (promotionId != null) {
            seedAttendances(promotionId, memberIds, now.toLocalDate(), nowTs);
        }

        long elapsedMs = System.currentTimeMillis() - startMs;
        log.info("[SeedData] Completed bulk seed in {}ms (members={}, products={}, tx>={})",
                elapsedMs, memberIds.size(), productIds.size(), transactionCount);
    }

    private long queryMaxId(String tableName) {
        Long maxId = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + tableName, Long.class);
        return maxId != null ? maxId : 0L;
    }

    private void seedMembersAndWallets(
            int memberCount,
            String passwordHash,
            Timestamp nowTs,
            long maxMemberIdBefore
    ) {
        String batchSuffix = maxMemberIdBefore > 0 ? "_" + maxMemberIdBefore : "";
        List<Object[]> memberArgs = new ArrayList<>(memberCount + 1);
        memberArgs.add(new Object[]{
                "admin" + batchSuffix + "@itembay.com", passwordHash, "GM운영자", aes256CryptoConverter.convertToDatabaseColumn("010-0000-0000"),
                "카카오뱅크", aes256CryptoConverter.convertToDatabaseColumn("3333-00-0000001"), "ADMIN", "ACTIVE", nowTs, nowTs
        });

        for (int i = 1; i <= memberCount; i++) {
            String phone = String.format("010-%04d-%04d", (i / 1000) + 1000, i % 10000);
            String account = String.format("110-421-%06d", i);
            memberArgs.add(new Object[]{
                    "player" + i + batchSuffix + "@itembay.com",
                    passwordHash,
                    "용사_" + i,
                    aes256CryptoConverter.convertToDatabaseColumn(phone),
                    "신한은행",
                    aes256CryptoConverter.convertToDatabaseColumn(account),
                    "USER",
                    "ACTIVE",
                    nowTs,
                    nowTs
            });
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO members (
                    email, password_hash, game_nickname, phone_number,
                    refund_bank_name, refund_account_number, role, status, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, memberArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });

        List<Long> memberIds = jdbcTemplate.queryForList(
                "SELECT id FROM members WHERE id > ? ORDER BY id ASC", Long.class, maxMemberIdBefore);
        List<Object[]> walletArgs = new ArrayList<>(memberIds.size());
        for (Long memberId : memberIds) {
            walletArgs.add(new Object[]{memberId, 500_000L, nowTs, nowTs});
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO wallets (member_id, balance, created_at, updated_at)
                VALUES (?, ?, ?, ?)
                """, walletArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });
    }

    private void seedProductsAndPackageItems(int productCount, Timestamp nowTs, long maxProductIdBefore) {
        List<Object[]> productArgs = new ArrayList<>(productCount);
        for (int i = 1; i <= productCount; i++) {
            String category = CATEGORIES[i % CATEGORIES.length];
            long price = ((i % 20) + 1) * 3_300L;
            int stock = (i <= 10) ? 50 : 5_000;
            String title = String.format("[시즌%d] %s 스페셜 패키지 #%d", (i % 5) + 1, category, i);
            String desc = "공식 웹 상점 전용 한정 구성품 및 추가 보너스 크리스탈이 포함된 패키지 #" + i;
            productArgs.add(new Object[]{
                    title, category, desc, price, stock, 0L, 0L, "ON_SALE", nowTs, nowTs
            });
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO products (
                    name, category, description, price, stock,
                    view_count, sales_count, status, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, productArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });

        List<Long> productIds = jdbcTemplate.queryForList(
                "SELECT id FROM products WHERE id > ? ORDER BY id ASC", Long.class, maxProductIdBefore);
        List<Object[]> itemArgs = new ArrayList<>(productIds.size() * 3);
        for (Long productId : productIds) {
            itemArgs.add(new Object[]{productId, "ITEM_CRYSTAL_" + (productId % 10), "유료 크리스탈 상자", 10});
            itemArgs.add(new Object[]{productId, "ITEM_SCROLL_SSR", "전설 강화 주문서", 3});
            itemArgs.add(new Object[]{productId, "ITEM_POTION_ELIXIR", "고농축 행동력 비약", 5});
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO package_items (product_id, item_code, item_name, quantity)
                VALUES (?, ?, ?, ?)
                """, itemArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });
    }

    private void seedCouponsAndPromotion(LocalDateTime now) {
        Timestamp nowTs = Timestamp.valueOf(now);
        Timestamp startAt = Timestamp.valueOf(now.minusDays(7));
        Timestamp endAt = Timestamp.valueOf(now.plusDays(30));

        jdbcTemplate.update("""
                INSERT INTO coupon_events (
                    title, discount_type, discount_value, min_order_amount,
                    total_quantity, issued_quantity, start_at, end_at, valid_days, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                "신규 시즌 오픈 선착순 5,000원 할인 쿠폰", "FIXED", 5_000L, 15_000L,
                100, 0, startAt, endAt, 14, nowTs, nowTs
        );

        jdbcTemplate.update("""
                INSERT INTO coupon_events (
                    title, discount_type, discount_value, min_order_amount,
                    total_quantity, issued_quantity, start_at, end_at, valid_days, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                "웹 상점 전용 10% 특별 할인 쿠폰", "PERCENT", 10L, 10_000L,
                500, 0, startAt, endAt, 14, nowTs, nowTs
        );

        jdbcTemplate.update("""
                INSERT INTO promotion_events (
                    title, banner_message, start_date, end_date, status, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                "공식 웹 상점 7일 연속 출석 마일리지 페스티벌",
                "매일 출석만 해도 100P, 7일 연속 달성 시 1,000P 보너스 우편 즉시 지급!",
                Date.valueOf(now.toLocalDate().minusDays(15)),
                Date.valueOf(now.toLocalDate().plusDays(45)),
                "ACTIVE",
                nowTs,
                nowTs
        );
    }

    private void seedOrdersAndTransactions(
            List<Long> memberIds,
            List<Long> walletIds,
            List<Long> productIds,
            int transactionCount,
            LocalDateTime now,
            long maxOrderIdBefore
    ) {
        if (memberIds.size() < 2 || productIds.isEmpty()) {
            return;
        }

        Long heavyMemberId = memberIds.get(1);
        Long heavyWalletId = walletIds.get(1);
        int heavyUserTxCount = Math.min(8_000, transactionCount / 2);

        List<Object[]> txArgs = new ArrayList<>(transactionCount);
        List<Object[]> orderArgs = new ArrayList<>(transactionCount / 2);

        for (int i = 1; i <= transactionCount; i++) {
            boolean isHeavyUser = (i <= heavyUserTxCount);
            int memberIdx = isHeavyUser ? 1 : (1 + (i % (memberIds.size() - 1)));
            Long memberId = memberIds.get(memberIdx);
            Long walletId = walletIds.get(memberIdx);
            Long productId = productIds.get(i % productIds.size());

            Timestamp txTime = Timestamp.valueOf(now.minusMinutes(transactionCount - i));

            if (i % 2 == 0) {
                String ref = String.format("SEED_CHG_%d_%07d", maxOrderIdBefore, i);
                txArgs.add(new Object[]{
                        walletId, "CHARGE", 33_000L, 500_000L, "시드 웹 캐시 충전", ref, txTime, txTime
                });
            } else {
                String orderNo = String.format("SEED_ORD_%d_%07d", maxOrderIdBefore, i);
                txArgs.add(new Object[]{
                        walletId, "PURCHASE", -16_500L, 483_500L, "시드 패키지 구매", orderNo, txTime, txTime
                });
                orderArgs.add(new Object[]{
                        orderNo, memberId, productId, 1, 16_500L, 0L, 16_500L,
                        "CHAR_" + (isHeavyUser ? "HEAVY_1" : memberIdx),
                        "PAID", "SENT", "MAIL_SEED_" + i, txTime, txTime
                });
            }
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO wallet_transactions (
                    wallet_id, type, amount, balance_after, description, reference_id, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, txArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });

        jdbcTemplate.batchUpdate("""
                INSERT INTO orders (
                    order_no, member_id, product_id, quantity, original_amount, discount_amount,
                    final_amount, game_character_id, status, delivery_status, mail_receipt_id,
                    created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, orderArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });

        List<Long> orderIds = jdbcTemplate.queryForList(
                "SELECT id FROM orders WHERE id > ? ORDER BY id ASC", Long.class, maxOrderIdBefore);
        List<Object[]> orderItemArgs = new ArrayList<>(orderIds.size() * 2);
        for (Long orderId : orderIds) {
            orderItemArgs.add(new Object[]{orderId, "ITEM_CRYSTAL_PACK", "유료 크리스탈 상자", 10});
            orderItemArgs.add(new Object[]{orderId, "ITEM_SCROLL_SSR", "전설 강화 주문서", 3});
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO order_items (order_id, item_code, item_name, quantity)
                VALUES (?, ?, ?, ?)
                """, orderItemArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });

        log.debug("[SeedData] Heavy test user configured: memberId={}, walletId={}", heavyMemberId, heavyWalletId);
    }

    private void seedAttendances(Long promotionId, List<Long> memberIds, LocalDate today, Timestamp nowTs) {
        int participantSlice = Math.min(500, memberIds.size() - 1);
        List<Object[]> attArgs = new ArrayList<>(participantSlice * 3);

        for (int i = 1; i <= participantSlice; i++) {
            Long memberId = memberIds.get(i);
            for (int dayOffset = 3; dayOffset >= 1; dayOffset--) {
                int streak = 4 - dayOffset;
                attArgs.add(new Object[]{
                        promotionId,
                        memberId,
                        Date.valueOf(today.minusDays(dayOffset)),
                        streak,
                        "ITEM_WEB_MILEAGE_100",
                        100,
                        "VALID",
                        "MAIL_ATT_SEED_" + i + "_" + streak,
                        nowTs,
                        nowTs
                });
            }
        }

        jdbcTemplate.batchUpdate("""
                INSERT INTO attendance_records (
                    promotion_id, member_id, attendance_date, streak_day,
                    reward_item_code, reward_point, status, mail_receipt_id, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, attArgs, BATCH_SIZE, (ps, row) -> {
            for (int idx = 0; idx < row.length; idx++) {
                ps.setObject(idx + 1, row[idx]);
            }
        });
    }
}
