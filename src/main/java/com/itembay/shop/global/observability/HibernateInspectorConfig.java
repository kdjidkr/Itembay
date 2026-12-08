package com.itembay.shop.global.observability;

import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HibernateInspectorConfig {

    @Bean
    public HibernatePropertiesCustomizer sqlStatementInspectorCustomizer(SqlStatementInspector inspector) {
        return hibernateProperties ->
                hibernateProperties.put(AvailableSettings.STATEMENT_INSPECTOR, inspector);
    }
}
