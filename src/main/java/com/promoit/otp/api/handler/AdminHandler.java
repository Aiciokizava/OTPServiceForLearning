package com.promoit.otp.api.handler;

import com.promoit.otp.service.OtpConfigService;
import com.promoit.otp.service.UserService;
import com.sun.net.httpserver.HttpExchange;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AdminHandler extends BaseHandler {
    private final OtpConfigService configService;
    private final UserService userService;

    public AdminHandler(OtpConfigService configService, UserService userService) {
        this.configService = configService;
        this.userService = userService;
    }

    @Override
    protected void doHandle(HttpExchange ex) throws Exception {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if (path.endsWith("/admin/config") && method.equalsIgnoreCase("GET")) getConfig(ex);
        else if (path.endsWith("/admin/config") && method.equalsIgnoreCase("PUT")) updateConfig(ex);
        else if (path.endsWith("/admin/users") && method.equalsIgnoreCase("GET")) listUsers(ex);
        else if (path.matches(".*/admin/users/\\d+") && method.equalsIgnoreCase("DELETE")) deleteUser(ex);
        else sendJson(ex, 404, Map.of("error", "Not found"));
    }

    private void getConfig(HttpExchange ex) throws Exception {
        var cfg = configService.get();
        sendJson(ex, 200, Map.of(
                "codeLength", cfg.getCodeLength(),
                "ttlSeconds", cfg.getTtlSeconds()));
    }

    @SuppressWarnings("unchecked")
    private void updateConfig(HttpExchange ex) throws Exception {
        Map<String, Object> body = readJson(ex, Map.class);
        int codeLength = ((Number) body.get("codeLength")).intValue();
        int ttlSeconds = ((Number) body.get("ttlSeconds")).intValue();
        var cfg = configService.update(codeLength, ttlSeconds);
        sendJson(ex, 200, Map.of(
                "codeLength", cfg.getCodeLength(),
                "ttlSeconds", cfg.getTtlSeconds()));
    }

    private void listUsers(HttpExchange ex) throws Exception {
        List<Map<String, Object>> users = userService.listNonAdminUsers().stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "login", u.getLogin(),
                        "role", u.getRole().name(),
                        "createdAt", u.getCreatedAt().toString()))
                .collect(Collectors.toList());
        sendJson(ex, 200, users);
    }

    private void deleteUser(HttpExchange ex) throws Exception {
        String path = ex.getRequestURI().getPath();
        String idStr = path.substring(path.lastIndexOf('/') + 1);
        Long id = Long.parseLong(idStr);
        userService.deleteUser(id);
        sendJson(ex, 200, Map.of("message", "User deleted", "id", id));
    }
}
