package com.promoit.otp.api;

import com.promoit.otp.api.filter.AuthFilter;
import com.promoit.otp.api.filter.LoggingFilter;
import com.promoit.otp.api.handler.AdminHandler;
import com.promoit.otp.api.handler.AuthHandler;
import com.promoit.otp.api.handler.UserHandler;
import com.promoit.otp.model.UserRole;
import com.promoit.otp.service.OtpConfigService;
import com.promoit.otp.service.OtpService;
import com.promoit.otp.service.TokenService;
import com.promoit.otp.service.UserService;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class HttpServerStarter {
    private static final Logger log = LoggerFactory.getLogger(HttpServerStarter.class);

    private final int port;
    private HttpServer server;

    private final UserService userService;
    private final OtpService otpService;
    private final OtpConfigService configService;
    private final TokenService tokenService;

    public HttpServerStarter(int port, UserService userService, OtpService otpService,
                             OtpConfigService configService, TokenService tokenService) {
        this.port = port;
        this.userService = userService;
        this.otpService = otpService;
        this.configService = configService;
        this.tokenService = tokenService;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        LoggingFilter loggingFilter = new LoggingFilter();

        // Auth endpoints (public)
        HttpContext authCtx = server.createContext("/api/auth", new AuthHandler(userService));
        authCtx.getFilters().add(loggingFilter);

        // User endpoints (requires token)
        HttpContext userCtx = server.createContext("/api/user", new UserHandler(otpService));
        userCtx.getFilters().add(loggingFilter);
        userCtx.getFilters().add(new AuthFilter(tokenService, UserRole.USER));

        // Admin endpoints (requires ADMIN role)
        HttpContext adminCtx = server.createContext("/api/admin", new AdminHandler(configService, userService));
        adminCtx.getFilters().add(loggingFilter);
        adminCtx.getFilters().add(new AuthFilter(tokenService, UserRole.ADMIN));

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();
        log.info("HTTP server started on port {}", port);
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            log.info("HTTP server stopped");
        }
    }
}
