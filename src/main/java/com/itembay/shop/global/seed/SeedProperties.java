package com.itembay.shop.global.seed;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "itembay.seed")
public class SeedProperties {

    private boolean enabled = false;
    private int memberCount = 1000;
    private int productCount = 500;
    private int transactionCount = 20000;
}
