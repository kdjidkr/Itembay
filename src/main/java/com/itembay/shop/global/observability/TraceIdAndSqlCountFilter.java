package com.itembay.shop.global.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdAndSqlCountFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String SQL_COUNT_HEADER = "X-Sql-Count";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String traceId = resolveTraceId(request);
        MDC.put(TRACE_ID_KEY, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        QueryCountHolder.start();

        long startNs = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            int sqlCount = QueryCountHolder.getCount();
            if (!response.isCommitted()) {
                response.setHeader(SQL_COUNT_HEADER, String.valueOf(sqlCount));
            }

            String method = request.getMethod();
            String uri = formatRequestUri(request);
            int status = response.getStatus();

            if (elapsedMs >= 1000 || sqlCount >= 15) {
                log.warn("[REQ-SUMMARY] {} {} -> status={} | elapsed={}ms | sqlCount={}",
                        method, uri, status, elapsedMs, sqlCount);
            } else {
                log.info("[REQ-SUMMARY] {} {} -> status={} | elapsed={}ms | sqlCount={}",
                        method, uri, status, elapsedMs, sqlCount);
            }

            QueryCountHolder.clear();
            MDC.remove(TRACE_ID_KEY);
        }
    }

    private String resolveTraceId(HttpServletRequest request) {
        String incoming = request.getHeader(TRACE_ID_HEADER);
        if (StringUtils.hasText(incoming)) {
            return incoming.trim();
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String formatRequestUri(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        return StringUtils.hasText(query) ? uri + "?" + query : uri;
    }
}
