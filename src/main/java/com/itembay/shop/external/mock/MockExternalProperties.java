package com.itembay.shop.external.mock;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "itembay.external.mock")
public class MockExternalProperties {

    private PgSettings pg = new PgSettings();
    private GameMailSettings gameMail = new GameMailSettings();

    @Getter
    @Setter
    public static class PgSettings {
        private long minDelayMs = 100;
        private long maxDelayMs = 300;
        private double failureRate = 0.0;
        private boolean duplicateWebhook = false;
    }

    @Getter
    @Setter
    public static class GameMailSettings {
        private long minDelayMs = 50;
        private long maxDelayMs = 200;
        private double failureRate = 0.0;
    }
}
