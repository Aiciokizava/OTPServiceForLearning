package com.promoit.otp.dao;

import com.promoit.otp.config.DatabaseConfig;
import com.promoit.otp.model.OtpConfig;

import java.sql.*;

public class OtpConfigDao {

    public OtpConfig get() {
        String sql = "SELECT code_length, ttl_seconds FROM otp_config WHERE id = 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_seconds"));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return new OtpConfig(6, 300);
    }

    public void update(OtpConfig cfg) {
        String sql = "UPDATE otp_config SET code_length = ?, ttl_seconds = ? WHERE id = 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cfg.getCodeLength());
            ps.setInt(2, cfg.getTtlSeconds());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
