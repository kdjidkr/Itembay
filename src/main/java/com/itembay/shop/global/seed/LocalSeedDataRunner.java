package com.itembay.shop.global.seed;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "itembay.seed", name = "enabled", havingValue = "true")
public class LocalSeedDataRunner implements ApplicationRunner {

    private final SeedProperties seedProperties;
    private final SeedDataService seedDataService;

    @Override
    public void run(ApplicationArguments args) {
        seedDataService.seedIfEmpty(
                seedProperties.getMemberCount(),
                seedProperties.getProductCount(),
                seedProperties.getTransactionCount()
        );
    }
}
