package com.promoit.otp.service;

import com.promoit.otp.dao.OtpConfigDao;
import com.promoit.otp.model.OtpConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OtpConfigService {
    private static final Logger log = LoggerFactory.getLogger(OtpConfigService.class);
    private final OtpConfigDao dao;

    public OtpConfigService(OtpConfigDao dao) { this.dao = dao; }

    public OtpConfig get() { return dao.get(); }

    public OtpConfig update(int codeLength, int ttlSeconds) {
        if (codeLength < 4 || codeLength > 10)
            throw new IllegalArgumentException("codeLength must be between 4 and 10");
        if (ttlSeconds < 30 || ttlSeconds > 86400)
            throw new IllegalArgumentException("ttlSeconds must be between 30 and 86400");
        OtpConfig cfg = new OtpConfig(codeLength, ttlSeconds);
        dao.update(cfg);
        log.info("OTP config updated: length={}, ttl={}s", codeLength, ttlSeconds);
        return cfg;
    }
}
