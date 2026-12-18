package com.recycleconnect.repositories;

import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.models.User;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepository extends BaseRepository {
    private static final String BASE_SELECT = """
            SELECT u.id, u.role_id, r.name AS role_name, u.full_name, u.email, u.password_hash,
                   u.phone, u.city, u.region, u.country, u.address, u.bio, u.avatar_url,
                   u.account_status, u.email_verified, u.two_factor_enabled, u.email_notifications_enabled,
                   u.last_login_at, u.created_at, u.updated_at
            FROM users u
            JOIN roles r ON u.role_id = r.id
            """;

    public UserRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Optional<User> findById(long id) {
        String sql = BASE_SELECT + " WHERE u.id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to find user by id", ex);
        }
    }

    public Optional<User> findByEmail(String email) {
        String sql = BASE_SELECT + " WHERE LOWER(u.email) = LOWER(?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to find user by email", ex);
        }
    }

    public Long findRoleIdByName(Connection conn, UserRole role) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM roles WHERE name = ?")) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }
                throw new IllegalStateException("Role not seeded in database: " + role.name());
            }
        }
    }

    public User create(Connection conn, User user) throws SQLException {
        Long roleId = findRoleIdByName(conn, user.getRole());
        String sql = """
                INSERT INTO users (role_id, full_name, email, password_hash, phone, city, region, country, address, bio, account_status, email_verified, two_factor_enabled, email_notifications_enabled)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, roleId);
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getEmail().toLowerCase());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getCity());
            ps.setString(7, user.getRegion());
            ps.setString(8, user.getCountry() != null ? user.getCountry() : "Ethiopia");
            ps.setString(9, user.getAddress());
            ps.setString(10, user.getBio());
            ps.setString(11, (user.getAccountStatus() != null ? user.getAccountStatus() : AccountStatus.ACTIVE).name());
            ps.setBoolean(12, user.isEmailVerified());
            ps.setBoolean(13, user.isTwoFactorEnabled());
            ps.setBoolean(14, user.isEmailNotificationsEnabled());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getLong(1));
                    user.setRoleId(roleId);
                    user.setCreatedAt(Instant.now());
                    user.setUpdatedAt(Instant.now());
                    return user;
                }
                throw new SQLException("Creating user failed, no ID returned");
            }
        }
    }

    public User create(User user) {
        try (Connection conn = getConnection()) {
            return create(conn, user);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create user", ex);
        }
    }

    public void updateProfile(long userId, String fullName, String phone, String city, String region, String country, String address, String bio) {
        String sql = """
                UPDATE users
                SET full_name = ?, phone = ?, city = ?, region = ?, country = ?, address = ?, bio = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setString(3, city);
            ps.setString(4, region);
            ps.setString(5, country != null && !country.isBlank() ? country : "Ethiopia");
            ps.setString(6, address);
            ps.setString(7, bio);
            ps.setLong(8, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update profile", ex);
        }
    }

    public void updateLastLogin(long userId) {
        String sql = "UPDATE users SET last_login_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update last login", ex);
        }
    }

    public void updatePasswordHash(long userId, String newHash) {
        String sql = "UPDATE users SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update password", ex);
        }
    }

    public void updateStatus(long userId, AccountStatus status) {
        String sql = "UPDATE users SET account_status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update account status", ex);
        }
    }

    public List<User> searchUsers(String search, String role, String status, int page, int pageSize) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, role, status);
        sql.append(" ORDER BY u.created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<User> users = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapRow(rs));
                }
            }
            return users;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list users", ex);
        }
    }

    public long countUsers(String search, String role, String status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM users u JOIN roles r ON u.role_id = r.id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, role, status);
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count users", ex);
        }
    }

    public long countByRole(UserRole role) {
        String sql = "SELECT COUNT(*) FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count users by role", ex);
        }
    }

    public void createPasswordResetToken(long userId, String tokenHash, Instant expiresAt) {
        String sql = "INSERT INTO password_reset_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, tokenHash);
            ps.setTimestamp(3, Timestamp.from(expiresAt));
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to store password reset token", ex);
        }
    }

    public Optional<Long> findValidUserIdByResetTokenHash(String tokenHash) {
        String sql = """
                SELECT user_id FROM password_reset_tokens
                WHERE token_hash = ? AND used_at IS NULL AND expires_at > CURRENT_TIMESTAMP
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("user_id")) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to look up password reset token", ex);
        }
    }

    public void markResetTokenUsed(String tokenHash) {
        String sql = "UPDATE password_reset_tokens SET used_at = CURRENT_TIMESTAMP WHERE token_hash = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark reset token used", ex);
        }
    }

    public void markEmailVerified(long userId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE users SET email_verified = TRUE, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to verify user email", ex);
        }
    }

    public void setTwoFactorEnabled(long userId, boolean enabled) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE users SET two_factor_enabled = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setBoolean(1, enabled);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update 2FA setting", ex);
        }
    }

    public void setEmailNotificationsEnabled(long userId, boolean enabled) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE users SET email_notifications_enabled = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setBoolean(1, enabled);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update email notification preference", ex);
        }
    }

    public void createEmailVerificationToken(long userId, String tokenHash, String codeHash, Instant expiresAt) {
        String sql = "INSERT INTO email_verification_tokens (user_id, token_hash, code_hash, expires_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, tokenHash);
            ps.setString(3, codeHash);
            ps.setTimestamp(4, Timestamp.from(expiresAt));
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to store email verification token", ex);
        }
    }

    public Optional<Long> findValidUserIdByEmailVerificationTokenHash(String tokenHash) {
        String sql = """
                SELECT user_id FROM email_verification_tokens
                WHERE token_hash = ? AND verified_at IS NULL AND expires_at > CURRENT_TIMESTAMP
                ORDER BY created_at DESC LIMIT 1
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("user_id")) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to lookup verification token", ex);
        }
    }

    public boolean hasValidVerificationCodeHash(long userId, String codeHash) {
        String sql = """
                SELECT 1 FROM email_verification_tokens
                WHERE user_id = ? AND code_hash = ? AND verified_at IS NULL AND expires_at > CURRENT_TIMESTAMP
                ORDER BY created_at DESC LIMIT 1
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, codeHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to verify email OTP code", ex);
        }
    }

    public void markAllVerificationTokensUsed(long userId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE email_verification_tokens SET verified_at = CURRENT_TIMESTAMP WHERE user_id = ? AND verified_at IS NULL")) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark verification tokens used", ex);
        }
    }

    public record TwoFactorChallengeRecord(long id, long userId, String otpHash, int attempts) {}

    public void createTwoFactorChallenge(long userId, String challengeTokenHash, String otpHash, Instant expiresAt) {
        String sql = "INSERT INTO two_factor_challenges (user_id, challenge_token_hash, otp_hash, expires_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, challengeTokenHash);
            ps.setString(3, otpHash);
            ps.setTimestamp(4, Timestamp.from(expiresAt));
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create 2FA challenge", ex);
        }
    }

    public Optional<TwoFactorChallengeRecord> findActiveTwoFactorChallenge(String challengeTokenHash) {
        String sql = """
                SELECT id, user_id, otp_hash, attempts FROM two_factor_challenges
                WHERE challenge_token_hash = ? AND verified_at IS NULL AND expires_at > CURRENT_TIMESTAMP
                ORDER BY created_at DESC LIMIT 1
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, challengeTokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new TwoFactorChallengeRecord(
                            rs.getLong("id"), rs.getLong("user_id"), rs.getString("otp_hash"), rs.getInt("attempts")));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to lookup 2FA challenge", ex);
        }
    }

    public void incrementTwoFactorAttempts(long challengeId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE two_factor_challenges SET attempts = attempts + 1 WHERE id = ?")) {
            ps.setLong(1, challengeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to increment 2FA attempts", ex);
        }
    }

    public void markTwoFactorChallengeVerified(long challengeId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE two_factor_challenges SET verified_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setLong(1, challengeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to complete 2FA challenge", ex);
        }
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String search, String role, String status) {
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(u.full_name) LIKE LOWER(?) OR LOWER(u.email) LIKE LOWER(?) OR LOWER(COALESCE(u.city, '')) LIKE LOWER(?)) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (role != null && !role.isBlank()) {
            sql.append(" AND r.name = ? ");
            params.add(role.trim().toUpperCase());
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND u.account_status = ? ");
            params.add(status.trim().toUpperCase());
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setRoleId(rs.getLong("role_id"));
        u.setRole(UserRole.valueOf(rs.getString("role_name")));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setPhone(rs.getString("phone"));
        u.setCity(rs.getString("city"));
        u.setRegion(rs.getString("region"));
        u.setCountry(rs.getString("country"));
        u.setAddress(rs.getString("address"));
        u.setBio(rs.getString("bio"));
        u.setAvatarUrl(rs.getString("avatar_url"));
        u.setAccountStatus(AccountStatus.valueOf(rs.getString("account_status")));
        u.setEmailVerified(rs.getBoolean("email_verified"));
        u.setTwoFactorEnabled(rs.getBoolean("two_factor_enabled"));
        u.setEmailNotificationsEnabled(rs.getBoolean("email_notifications_enabled"));
        u.setLastLoginAt(getInstant(rs, "last_login_at"));
        u.setCreatedAt(getInstant(rs, "created_at"));
        u.setUpdatedAt(getInstant(rs, "updated_at"));
        return u;
    }
}
