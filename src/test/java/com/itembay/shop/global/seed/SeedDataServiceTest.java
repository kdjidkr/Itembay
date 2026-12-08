package com.itembay.shop.global.seed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SeedDataServiceTest {

    @Autowired
    private SeedDataService seedDataService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("대용량 시드 데이터 생성기가 회원, 지갑, 상품, 구성품, 주문, 거래내역을 정상 적재한다")
    void seedBulkDataInsertsAllDomains() {
        Long beforeMembers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM members", Long.class);
        Long beforeProducts = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Long.class);
        Long beforeTx = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wallet_transactions", Long.class);

        seedDataService.seedBulkData(30, 15, 120);

        Long afterMembers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM members", Long.class);
        Long afterProducts = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Long.class);
        Long afterPackageItems = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM package_items", Long.class);
        Long afterTx = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wallet_transactions", Long.class);

        assertThat(afterMembers - beforeMembers).isEqualTo(31L);
        assertThat(afterProducts - beforeProducts).isEqualTo(15L);
        assertThat(afterPackageItems).isGreaterThanOrEqualTo(45L);
        assertThat(afterTx - beforeTx).isEqualTo(120L);
    }
}
