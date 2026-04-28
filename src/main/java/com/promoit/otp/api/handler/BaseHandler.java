package com.promoit.otp.api.handler;

import com.promoit.otp.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public abstract class BaseHandler implements HttpHandler {
    protected static final Logger log = LoggerFactory.getLogger(BaseHandler.class);

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            doHandle(exchange);
        } catch (IllegalArgumentException e) {
            log.warn("Bad request: {}", e.getMessage());
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        } catch (SecurityException e) {
            log.warn("Security error: {}", e.getMessage());
            sendJson(exchange, 403, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Internal error: {}", e.getMessage(), e);
            sendJson(exchange, 500, Map.of("error", "Internal server error"));
        } finally {
            exchange.close();
        }
    }

    protected abstract void doHandle(HttpExchange exchange) throws Exception;

    protected String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    protected <T> T readJson(HttpExchange exchange, Class<T> clazz) throws IOException {
        String body = readBody(exchange);
        if (body == null || body.isBlank()) throw new IllegalArgumentException("Request body is empty");
        return JsonUtil.fromJson(body, clazz);
    }

    protected void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonUtil.toJson(payload).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
