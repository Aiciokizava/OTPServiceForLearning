package com.promoit.otp.service;

import com.promoit.otp.config.AppConfig;
import com.promoit.otp.dao.OtpCodeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExpirationScheduler {
    private static final Logger log = LoggerFactory.getLogger(ExpirationScheduler.class);
    private final OtpCodeDao dao;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "otp-expiration-scheduler");
        t.setDaemon(true);
        return t;
    });

    public ExpirationScheduler(OtpCodeDao dao) { this.dao = dao; }

    public void start() {
        int interval = AppConfig.getInt("otp.expiration.check.interval", 30);
        executor.scheduleAtFixedRate(() -> {
            try {
                int affected = dao.markExpired(LocalDateTime.now());
                if (affected > 0) log.info("Marked {} OTP codes as EXPIRED", affected);
            } catch (Exception e) {
                log.error("Error in expiration scheduler: {}", e.getMessage(), e);
            }
        }, interval, interval, TimeUnit.SECONDS);
        log.info("Expiration scheduler started with interval={}s", interval);
    }

    public void stop() { executor.shutdownNow(); }
}
