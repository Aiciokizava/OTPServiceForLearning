package com.promoit.otp.api.handler;

import com.promoit.otp.service.OtpService;
import com.sun.net.httpserver.HttpExchange;

import java.util.Map;

public class UserHandler extends BaseHandler {
    private final OtpService otpService;

    public UserHandler(OtpService otpService) { this.otpService = otpService; }

    @Override
    protected void doHandle(HttpExchange ex) throws Exception {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if (path.endsWith("/otp/generate") && method.equalsIgnoreCase("POST")) generate(ex);
        else if (path.endsWith("/otp/validate") && method.equalsIgnoreCase("POST")) validate(ex);
        else sendJson(ex, 404, Map.of("error", "Not found"));
    }

    @SuppressWarnings("unchecked")
    private void generate(HttpExchange ex) throws Exception {
        Long userId = (Long) ex.getAttribute("userId");
        Map<String, Object> body = readJson(ex, Map.class);
        String operationId = (String) body.get("operationId");
        String channelStr = (String) body.getOrDefault("channel", "FILE");
        String destination = (String) body.get("destination");

        OtpService.Channel channel = OtpService.Channel.valueOf(channelStr.toUpperCase());
        var otp = otpService.generateAndSend(userId, operationId, channel, destination);

        log.info("OTP generated for userId={} operationId={} via {}", userId, operationId, channel);
        sendJson(ex, 201, Map.of(
                "otpId", otp.getId(),
                "operationId", otp.getOperationId() == null ? "" : otp.getOperationId(),
                "status", otp.getStatus().name(),
                "expiresAt", otp.getExpiresAt().toString()
        ));
    }

    @SuppressWarnings("unchecked")
    private void validate(HttpExchange ex) throws Exception {
        Long userId = (Long) ex.getAttribute("userId");
        Map<String, Object> body = readJson(ex, Map.class);
        String code = (String) body.get("code");
        if (code == null) throw new IllegalArgumentException("code is required");

        boolean ok = otpService.validate(userId, code);
        sendJson(ex, ok ? 200 : 400, Map.of(
                "valid", ok,
                "message", ok ? "OTP is valid" : "OTP is invalid or expired"
        ));
    }
}
