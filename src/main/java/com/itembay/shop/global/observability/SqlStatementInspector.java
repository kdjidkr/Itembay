package com.itembay.shop.global.observability;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.stereotype.Component;

@Component
public class SqlStatementInspector implements StatementInspector {

    @Override
    public String inspect(String sql) {
        QueryCountHolder.increment();
        return sql;
    }
}
