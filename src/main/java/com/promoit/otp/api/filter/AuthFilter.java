package com.promoit.otp.api.filter;

import com.promoit.otp.model.UserRole;
import com.promoit.otp.service.TokenService;
import com.promoit.otp.util.JsonUtil;
import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

public class AuthFilter extends Filter {
    private static final Logger log = LoggerFactory.getLogger(AuthFilter.class);

    private final TokenService tokenService;
    private final UserRole requiredRole;

    public AuthFilter(TokenService tokenService, UserRole requiredRole) {
        this.tokenService = tokenService;
        this.requiredRole = requiredRole;
    }

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            respond(exchange, 401, "Missing or invalid Authorization header");
            return;
        }
        String token = authHeader.substring("Bearer ".length()).trim();
        Optional<TokenService.TokenInfo> maybe = tokenService.validate(token);
        if (maybe.isEmpty()) {
            respond(exchange, 401, "Invalid or expired token");
            return;
        }
        TokenService.TokenInfo info = maybe.get();
        if (requiredRole == UserRole.ADMIN && info.role != UserRole.ADMIN) {
            log.warn("Access denied for user {} to admin endpoint", info.login);
            respond(exchange, 403, "Admin role required");
            return;
        }
        exchange.setAttribute("userId", info.userId);
        exchange.setAttribute("userLogin", info.login);
        exchange.setAttribute("userRole", info.role);
        chain.doFilter(exchange);
    }

    private void respond(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = JsonUtil.toJson(Map.of("error", message)).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    @Override
    public String description() { return "Authentication/authorization filter"; }
}
