package com.promoit.otp;

import com.promoit.otp.api.HttpServerStarter;
import com.promoit.otp.config.AppConfig;
import com.promoit.otp.config.DatabaseConfig;
import com.promoit.otp.dao.OtpCodeDao;
import com.promoit.otp.dao.OtpConfigDao;
import com.promoit.otp.dao.UserDao;
import com.promoit.otp.service.*;
import com.promoit.otp.service.notification.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OtpApplication {
    private static final Logger log = LoggerFactory.getLogger(OtpApplication.class);

    public static void main(String[] args) throws Exception {
        log.info("Starting OTP Service...");

        DatabaseConfig.initSchema();

        UserDao userDao = new UserDao();
        OtpCodeDao otpCodeDao = new OtpCodeDao();
        OtpConfigDao otpConfigDao = new OtpConfigDao();

        TokenService tokenService = new TokenService();
        UserService userService = new UserService(userDao, tokenService);
        OtpConfigService configService = new OtpConfigService(otpConfigDao);

        EmailNotificationService email = safeInit(EmailNotificationService::new, "Email");
        SmsNotificationService sms = safeInit(SmsNotificationService::new, "SMS");
        TelegramNotificationService telegram = safeInit(TelegramNotificationService::new, "Telegram");
        FileNotificationService file = new FileNotificationService();

        OtpService otpService = new OtpService(otpCodeDao, configService, email, sms, telegram, file);

        ExpirationScheduler scheduler = new ExpirationScheduler(otpCodeDao);
        scheduler.start();

        int port = AppConfig.getInt("server.port", 8080);
        HttpServerStarter starter = new HttpServerStarter(port, userService, otpService, configService, tokenService);
        starter.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutdown hook triggered");
            starter.stop();
            scheduler.stop();
        }));
    }

    @FunctionalInterface
    interface ServiceSupplier<T> { T create(); }

    /**
     * Безопасная инициализация сервиса уведомлений: если конфигурация отсутствует/битая — возвращается
     * сервис-заглушка, чтобы приложение могло запуститься для тестирования других каналов.
     */
    @SuppressWarnings("unchecked")
    private static <T> T safeInit(ServiceSupplier<T> supplier, String name) {
        try {
            return supplier.create();
        } catch (Exception e) {
            log.warn("{} notification service is unavailable ({}) — using file fallback", name, e.getMessage());
            return (T) new FileNotificationService();
        }
    }
}
