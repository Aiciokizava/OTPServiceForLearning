package com.promoit.otp.dao;

import com.promoit.otp.config.DatabaseConfig;
import com.promoit.otp.model.OtpCode;
import com.promoit.otp.model.OtpStatus;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {

    public OtpCode save(OtpCode otp) {
        String sql = "INSERT INTO otp_codes(user_id, operation_id, code, status, expires_at) " +
                "VALUES (?, ?, ?, ?, ?) RETURNING id, created_at";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, otp.getUserId());
            ps.setString(2, otp.getOperationId());
            ps.setString(3, otp.getCode());
            ps.setString(4, otp.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(otp.getExpiresAt()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    otp.setId(rs.getLong("id"));
                    otp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                }
            }
            return otp;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Optional<OtpCode> findActiveByUserAndCode(Long userId, String code) {
        String sql = "SELECT * FROM otp_codes WHERE user_id = ? AND code = ? AND status = 'ACTIVE'";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public void updateStatus(Long id, OtpStatus status) {
        String sql = "UPDATE otp_codes SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public int markExpired(LocalDateTime now) {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at < ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(now));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private OtpCode map(ResultSet rs) throws SQLException {
        OtpCode o = new OtpCode();
        o.setId(rs.getLong("id"));
        o.setUserId(rs.getLong("user_id"));
        o.setOperationId(rs.getString("operation_id"));
        o.setCode(rs.getString("code"));
        o.setStatus(OtpStatus.valueOf(rs.getString("status")));
        o.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        o.setExpiresAt(rs.getTimestamp("expires_at").toLocalDateTime());
        return o;
    }
}
