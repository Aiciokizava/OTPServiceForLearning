package com.promoit.otp.api.handler;

import com.promoit.otp.model.UserRole;
import com.promoit.otp.service.UserService;
import com.sun.net.httpserver.HttpExchange;

import java.util.Map;

public class AuthHandler extends BaseHandler {
    private final UserService userService;

    public AuthHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doHandle(HttpExchange ex) throws Exception {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if (!method.equalsIgnoreCase("POST")) {
            sendJson(ex, 405, Map.of("error", "Method not allowed"));
            return;
        }
        if (path.endsWith("/register")) register(ex);
        else if (path.endsWith("/login")) login(ex);
        else sendJson(ex, 404, Map.of("error", "Not found"));
    }

    @SuppressWarnings("unchecked")
    private void register(HttpExchange ex) throws Exception {
        Map<String, Object> body = readJson(ex, Map.class);
        String login = (String) body.get("login");
        String password = (String) body.get("password");
        String roleStr = (String) body.getOrDefault("role", "USER");
        if (login == null || password == null)
            throw new IllegalArgumentException("login and password are required");

        UserRole role = UserRole.valueOf(roleStr.toUpperCase());
        var user = userService.register(login, password, role);
        sendJson(ex, 201, Map.of(
                "id", user.getId(),
                "login", user.getLogin(),
                "role", user.getRole().name()
        ));
    }

    @SuppressWarnings("unchecked")
    private void login(HttpExchange ex) throws Exception {
        Map<String, Object> body = readJson(ex, Map.class);
        String login = (String) body.get("login");
        String password = (String) body.get("password");
        if (login == null || password == null)
            throw new IllegalArgumentException("login and password are required");

        String token = userService.login(login, password);
        sendJson(ex, 200, Map.of("token", token));
    }
}
