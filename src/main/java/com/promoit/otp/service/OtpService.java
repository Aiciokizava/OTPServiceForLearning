package com.promoit.otp.service;

import com.promoit.otp.dao.OtpCodeDao;
import com.promoit.otp.model.OtpCode;
import com.promoit.otp.model.OtpConfig;
import com.promoit.otp.model.OtpStatus;
import com.promoit.otp.service.notification.*;
import com.promoit.otp.util.OtpGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Optional;

public class OtpService {
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    public enum Channel { EMAIL, SMS, TELEGRAM, FILE }

    private final OtpCodeDao otpCodeDao;
    private final OtpConfigService configService;
    private final EmailNotificationService emailService;
    private final SmsNotificationService smsService;
    private final TelegramNotificationService telegramService;
    private final FileNotificationService fileService;

    public OtpService(OtpCodeDao otpCodeDao, OtpConfigService configService,
                      EmailNotificationService emailService, SmsNotificationService smsService,
                      TelegramNotificationService telegramService, FileNotificationService fileService) {
        this.otpCodeDao = otpCodeDao;
        this.configService = configService;
        this.emailService = emailService;
        this.smsService = smsService;
        this.telegramService = telegramService;
        this.fileService = fileService;
    }

    public OtpCode generateAndSend(Long userId, String operationId, Channel channel, String destination) {
        OtpConfig cfg = configService.get();
        String code = OtpGenerator.generate(cfg.getCodeLength());

        OtpCode otp = new OtpCode();
        otp.setUserId(userId);
        otp.setOperationId(operationId);
        otp.setCode(code);
        otp.setStatus(OtpStatus.ACTIVE);
        otp.setExpiresAt(LocalDateTime.now().plusSeconds(cfg.getTtlSeconds()));
        otp = otpCodeDao.save(otp);

        log.info("Generated OTP id={} for user={} operation={} channel={}",
                otp.getId(), userId, operationId, channel);

        NotificationService sender = switch (channel) {
            case EMAIL -> emailService;
            case SMS -> smsService;
            case TELEGRAM -> telegramService;
            case FILE -> fileService;
        };
        try {
            sender.sendCode(destination == null ? "" : destination, code);
        } catch (Exception e) {
            log.error("Failed to deliver OTP via {}: {}", channel, e.getMessage());
            // Всегда пишем в файл как fallback
            fileService.sendCode(destination == null ? "fallback" : destination, code);
        }
        return otp;
    }

    public boolean validate(Long userId, String code) {
        Optional<OtpCode> maybe = otpCodeDao.findActiveByUserAndCode(userId, code);
        if (maybe.isEmpty()) {
            log.warn("OTP validation failed for user={}: not found or inactive", userId);
            return false;
        }
        OtpCode otp = maybe.get();
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            otpCodeDao.updateStatus(otp.getId(), OtpStatus.EXPIRED);
            log.warn("OTP id={} expired at validation time", otp.getId());
            return false;
        }
        otpCodeDao.updateStatus(otp.getId(), OtpStatus.USED);
        log.info("OTP id={} validated successfully for user={}", otp.getId(), userId);
        return true;
    }
}
