package com.promoit.otp.service;

import com.promoit.otp.config.AppConfig;
import com.promoit.otp.config.DatabaseConfig;
import com.promoit.otp.model.User;
import com.promoit.otp.model.UserRole;

import java.security.SecureRandom;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

public class TokenService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final int ttlMinutes = AppConfig.getInt("token.ttl.minutes", 60);

    public static class TokenInfo {
        public final Long userId;
        public final String login;
        public final UserRole role;
        public TokenInfo(Long userId, String login, UserRole role) {
            this.userId = userId; this.login = login; this.role = role;
        }
    }

    public String issueToken(User user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(ttlMinutes);

        String sql = "INSERT INTO auth_tokens(token, user_id, expires_at) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.setLong(2, user.getId());
            ps.setTimestamp(3, Timestamp.valueOf(expiresAt));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return token;
    }

    public Optional<TokenInfo> validate(String token) {
        String sql = """
            SELECT t.user_id, t.expires_at, u.login, u.role
            FROM auth_tokens t
            JOIN users u ON u.id = t.user_id
            WHERE t.token = ?
            """;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LocalDateTime expires = rs.getTimestamp("expires_at").toLocalDateTime();
                    if (expires.isBefore(LocalDateTime.now())) return Optional.empty();
                    return Optional.of(new TokenInfo(
                            rs.getLong("user_id"),
                            rs.getString("login"),
                            UserRole.valueOf(rs.getString("role"))
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public void revoke(String token) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM auth_tokens WHERE token = ?")) {
            ps.setString(1, token);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
