package com.promoit.otp.service.notification;

import com.promoit.otp.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;

public class FileNotificationService implements NotificationService {
    private static final Logger log = LoggerFactory.getLogger(FileNotificationService.class);
    private final Path filePath;

    public FileNotificationService() {
        this.filePath = Paths.get(AppConfig.get("otp.file.path", "otp_codes.log"));
    }

    @Override
    public void sendCode(String destination, String code) {
        String line = String.format("[%s] destination=%s code=%s%n",
                LocalDateTime.now(), destination, code);
        try {
            Files.writeString(filePath, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.info("OTP code written to file for destination={}", destination);
        } catch (IOException e) {
            log.error("Failed to write OTP to file: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to write OTP to file", e);
        }
    }
}
