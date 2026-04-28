package com.promoit.otp.api.filter;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.UUID;

public class LoggingFilter extends Filter {
    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        exchange.setAttribute("requestId", requestId);

        long start = System.currentTimeMillis();
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().toString();
        String remote = exchange.getRemoteAddress() != null ?
                exchange.getRemoteAddress().toString() : "unknown";

        log.info("[{}] --> {} {} from {}", requestId, method, path, remote);

        try {
            chain.doFilter(exchange);
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            int code = exchange.getResponseCode();
            log.info("[{}] <-- {} {} status={} ({} ms)", requestId, method, path, code, elapsed);
        }
    }

    @Override
    public String description() { return "Request/response logging filter"; }
}
