package com.recycleconnect.services;

import com.recycleconnect.config.AppConfig;
import com.recycleconnect.dto.LoginRequest;
import com.recycleconnect.dto.RegisterRequest;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.UnauthorizedException;
import com.recycleconnect.exceptions.ValidationException;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.User;
import com.recycleconnect.repositories.AuditLogRepository;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.UserRepository;
import com.recycleconnect.utils.PasswordUtil;
import com.recycleconnect.validators.InputValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DataSource dataSource;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppConfig appConfig;
    private EmailService emailService;

    public AuthService(DataSource dataSource, UserRepository userRepository, CompanyRepository companyRepository,
                       AuditLogRepository auditLogRepository, AppConfig appConfig) {
        this(dataSource, userRepository, companyRepository, auditLogRepository, appConfig, null);
    }

    public AuthService(DataSource dataSource, UserRepository userRepository, CompanyRepository companyRepository,
                       AuditLogRepository auditLogRepository, AppConfig appConfig, EmailService emailService) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.auditLogRepository = auditLogRepository;
        this.appConfig = appConfig;
        this.emailService = emailService;
    }

    public UserDto register(RegisterRequest req, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "fullName", req.getFullName(), "Full name", 150);
        InputValidator.validateEmail(errors, "email", req.getEmail());
        InputValidator.validatePassword(errors, "password", req.getPassword());
        InputValidator.requireNonBlank(errors, "city", req.getCity(), "City", 100);

        UserRole role = InputValidator.parseEnum(errors, "role", req.getRole(), UserRole.class, "Role");
        if (role == UserRole.ADMIN) {
            errors.put("role", "Administrator accounts cannot be self-registered");
        }

        if (role == UserRole.RECYCLING_COMPANY) {
            InputValidator.requireNonBlank(errors, "companyName", req.getCompanyName(), "Company name", 180);
            InputValidator.requireNonBlank(errors, "registrationNumber", req.getRegistrationNumber(), "Registration number", 100);
            InputValidator.requireNonBlank(errors, "businessAddress", req.getBusinessAddress(), "Business address", 255);
            InputValidator.requireNonBlank(errors, "phone", req.getPhone(), "Phone number", 40);
        }

        InputValidator.throwIfHasErrors(errors);

        String normalizedEmail = req.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("An account with this email already exists");
        }
        if (role == UserRole.RECYCLING_COMPANY &&
                companyRepository.existsByRegistrationNumber(req.getRegistrationNumber().trim(), null)) {
            throw new ConflictException("A recycling company with this registration number is already registered");
        }

        User user = new User();
        user.setRole(role);
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(PasswordUtil.hash(req.getPassword()));
        user.setPhone(InputValidator.clean(req.getPhone()));
        user.setCity(req.getCity().trim());
        user.setRegion(InputValidator.clean(req.getRegion()));
        user.setCountry(req.getCountry() != null && !req.getCountry().isBlank() ? req.getCountry().trim() : "Ethiopia");
        user.setAddress(InputValidator.clean(req.getAddress()));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                User createdUser = userRepository.create(conn, user);
                Company createdCompany = null;
                if (role == UserRole.RECYCLING_COMPANY) {
                    Company company = new Company();
                    company.setUserId(createdUser.getId());
                    company.setCompanyName(req.getCompanyName().trim());
                    company.setRegistrationNumber(req.getRegistrationNumber().trim());
                    company.setDescription(InputValidator.clean(req.getCompanyDescription()));
                    company.setBusinessAddress(req.getBusinessAddress().trim());
                    company.setContactEmail(normalizedEmail);
                    company.setPhoneNumber(req.getPhone().trim());
                    company.setWebsite(InputValidator.clean(req.getCompanyWebsite()));
                    company.setCity(req.getCity().trim());
                    company.setRegion(InputValidator.clean(req.getRegion()));
                    company.setCountry(createdUser.getCountry());
                    company.setRepresentativeName(createdUser.getFullName());
                    company.setVerificationStatus(VerificationStatus.PENDING);
                    createdCompany = companyRepository.create(conn, company);
                }
                conn.commit();

                auditLogRepository.log(createdUser.getId(), createdUser.getEmail(), "USER_REGISTERED",
                        "USER", createdUser.getId(), "Registered new " + role.name() + " account", ipAddress);

                issueVerificationEmail(createdUser);

                return UserDto.fromUser(createdUser).withCompany(createdCompany);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Registration failed due to database error", ex);
        }
    }

    public UserDto login(LoginRequest req, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.validateEmail(errors, "email", req.getEmail());
        if (req.getPassword() == null || req.getPassword().isBlank()) {
            errors.put("password", "Password is required");
        }
        InputValidator.throwIfHasErrors(errors);

        User user = userRepository.findByEmail(req.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!PasswordUtil.verify(req.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Your account has been suspended. Please contact platform support.");
        }
        if (user.getAccountStatus() == AccountStatus.PENDING) {
            throw new ForbiddenException("Your account is pending activation.");
        }

        if (user.isTwoFactorEnabled()) {
            String rawChallenge = randomUrlToken();
            String otpCode = randomSixDigitCode();
            userRepository.createTwoFactorChallenge(
                    user.getId(),
                    sha256(rawChallenge),
                    sha256(otpCode),
                    Instant.now().plus(10, ChronoUnit.MINUTES)
            );
            if (emailService != null) {
                emailService.sendTwoFactorCodeEmail(user, otpCode);
            }
            auditLogRepository.log(user.getId(), user.getEmail(), "USER_2FA_CHALLENGE", "USER", user.getId(),
                    "Issued 2FA login challenge via email", ipAddress);
            UserDto challengeDto = new UserDto();
            challengeDto.setEmail(user.getEmail());
            challengeDto.setTwoFactorRequired(true);
            challengeDto.setChallengeToken(rawChallenge);
            challengeDto.setMaskedEmail(maskEmail(user.getEmail()));
            return challengeDto;
        }

        userRepository.updateLastLogin(user.getId());
        auditLogRepository.log(user.getId(), user.getEmail(), "USER_LOGIN", "USER", user.getId(),
                "Successful user login", ipAddress);

        return enrichDto(user);
    }

    public UserDto verifyTwoFactor(String challengeToken, String code, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (challengeToken == null || challengeToken.isBlank()) {
            errors.put("challengeToken", "Challenge token is required");
        }
        if (code == null || !code.trim().matches("^\\d{6}$")) {
            errors.put("code", "Enter the 6-digit security code from your email");
        }
        InputValidator.throwIfHasErrors(errors);

        var challenge = userRepository.findActiveTwoFactorChallenge(sha256(challengeToken.trim()))
                .orElseThrow(() -> new UnauthorizedException("2FA verification session expired or is invalid. Please sign in again."));
        if (challenge.attempts() >= 5) {
            throw new ForbiddenException("Too many incorrect 2FA attempts. Please sign in again.");
        }
        if (!MessageDigest.isEqual(
                challenge.otpHash().getBytes(StandardCharsets.UTF_8),
                sha256(code.trim()).getBytes(StandardCharsets.UTF_8))) {
            userRepository.incrementTwoFactorAttempts(challenge.id());
            throw new UnauthorizedException("Invalid 2FA verification code");
        }

        userRepository.markTwoFactorChallengeVerified(challenge.id());
        User user = userRepository.findById(challenge.userId())
                .orElseThrow(() -> new UnauthorizedException("User account no longer exists"));
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Your account has been suspended.");
        }

        userRepository.updateLastLogin(user.getId());
        auditLogRepository.log(user.getId(), user.getEmail(), "USER_LOGIN_2FA", "USER", user.getId(),
                "Completed 2FA email login", ipAddress);
        return enrichDto(user);
    }

    public UserDto verifyEmail(String token, String email, String code, String ipAddress) {
        User targetUser;
        if (token != null && !token.isBlank()) {
            Long uid = userRepository.findValidUserIdByEmailVerificationTokenHash(sha256(token.trim()))
                    .orElseThrow(() -> new ValidationException("Verification link is invalid or has expired",
                            Map.of("token", "Invalid or expired verification token")));
            targetUser = userRepository.findById(uid)
                    .orElseThrow(() -> new UnauthorizedException("Account not found"));
        } else {
            Map<String, String> errors = new LinkedHashMap<>();
            InputValidator.validateEmail(errors, "email", email);
            if (code == null || !code.trim().matches("^\\d{6}$")) {
                errors.put("code", "Enter the 6-digit verification code sent to your email");
            }
            InputValidator.throwIfHasErrors(errors);
            targetUser = userRepository.findByEmail(email.trim().toLowerCase())
                    .orElseThrow(() -> new ValidationException("Verification code is invalid or expired",
                            Map.of("code", "Invalid verification code")));
            if (!userRepository.hasValidVerificationCodeHash(targetUser.getId(), sha256(code.trim()))) {
                throw new ValidationException("Verification code is invalid or expired",
                        Map.of("code", "Invalid or expired verification code"));
            }
        }

        userRepository.markEmailVerified(targetUser.getId());
        userRepository.markAllVerificationTokensUsed(targetUser.getId());
        auditLogRepository.log(targetUser.getId(), targetUser.getEmail(), "EMAIL_VERIFIED", "USER", targetUser.getId(),
                "Verified email address", ipAddress);

        User updated = userRepository.findById(targetUser.getId()).orElseThrow();
        if (emailService != null) {
            emailService.sendWelcomeVerifiedEmail(updated);
        }
        return enrichDto(updated);
    }

    public void resendVerification(Long authenticatedUserId, String email) {
        User target = null;
        if (authenticatedUserId != null) {
            target = userRepository.findById(authenticatedUserId).orElse(null);
        } else if (email != null && !email.isBlank()) {
            target = userRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        }
        if (target == null || target.isEmailVerified()) {
            return;
        }
        issueVerificationEmail(target);
    }

    public UserDto toggleTwoFactor(long userId, boolean enabled, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        if (enabled && !user.isEmailVerified()) {
            throw new ValidationException("Please verify your email address before enabling email 2FA",
                    Map.of("emailVerified", "Verify your email first"));
        }
        userRepository.setTwoFactorEnabled(userId, enabled);
        auditLogRepository.log(userId, user.getEmail(), enabled ? "USER_2FA_ENABLED" : "USER_2FA_DISABLED",
                "USER", userId, "Updated email 2FA setting to " + enabled, ipAddress);
        User updated = userRepository.findById(userId).orElseThrow();
        if (emailService != null) {
            emailService.sendSecurityAlertEmail(
                    updated,
                    enabled ? "Two-Factor Authentication Enabled" : "Two-Factor Authentication Disabled",
                    enabled
                            ? "Email two-factor authentication (2FA) has been enabled on your RecycleConnect account."
                            : "Email two-factor authentication (2FA) was disabled on your RecycleConnect account. If you didn't make this change, please reset your password immediately."
            );
        }
        return enrichDto(updated);
    }

    public UserDto updateEmailPreferences(long userId, boolean emailNotificationsEnabled) {
        userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        userRepository.setEmailNotificationsEnabled(userId, emailNotificationsEnabled);
        return enrichDto(userRepository.findById(userId).orElseThrow());
    }

    private void issueVerificationEmail(User user) {
        String rawToken = randomUrlToken();
        String otpCode = randomSixDigitCode();
        userRepository.createEmailVerificationToken(
                user.getId(),
                sha256(rawToken),
                sha256(otpCode),
                Instant.now().plus(24, ChronoUnit.HOURS)
        );
        if (emailService != null) {
            emailService.sendVerificationEmail(user, rawToken, otpCode);
        }
        if ("development".equalsIgnoreCase(appConfig.getAppEnv())
                || "test".equalsIgnoreCase(appConfig.getAppEnv())) {
            log.info("Verification code issued for {}: {}", user.getEmail(), otpCode);
        }
    }

    private UserDto enrichDto(User user) {
        UserDto dto = UserDto.fromUser(user);
        if (user.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(user.getId()).ifPresent(dto::withCompany);
        }
        return dto;
    }

    private String randomUrlToken() {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    private String randomSixDigitCode() {
        int code = RANDOM.nextInt(1_000_000);
        return String.format("%06d", code);
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return email;
        return email.charAt(0) + "***" + email.substring(at);
    }

    public UserDto getCurrentUser(long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Session user no longer exists"));
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Account is suspended");
        }
        UserDto dto = UserDto.fromUser(user);
        if (user.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(user.getId()).ifPresent(dto::withCompany);
        }
        return dto;
    }

    public String initiatePasswordReset(String email) {
        if (email == null || email.isBlank()) {
            throw new ValidationException("Email is required", Map.of("email", "Email is required"));
        }
        var optUser = userRepository.findByEmail(email.trim().toLowerCase());
        if (optUser.isEmpty()) {
            // Avoid user enumeration
            return null;
        }
        User user = optUser.get();
        String token = randomUrlToken();
        String tokenHash = sha256(token);
        userRepository.createPasswordResetToken(user.getId(), tokenHash, Instant.now().plus(30, ChronoUnit.MINUTES));
        if (emailService != null) {
            emailService.sendPasswordResetEmail(user, token);
        }
        boolean allowTokenReturn = !appConfig.isSmtpEnabled()
                && ("development".equalsIgnoreCase(appConfig.getAppEnv()) || "test".equalsIgnoreCase(appConfig.getAppEnv()));
        if (allowTokenReturn) {
            log.info("Development/test password reset token generated for {}: {}", user.getEmail(), token);
            return token;
        }
        return null;
    }

    public void resetPassword(String token, String newPassword) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (token == null || token.isBlank()) {
            errors.put("token", "Reset token is required");
        }
        InputValidator.validatePassword(errors, "newPassword", newPassword);
        InputValidator.throwIfHasErrors(errors);

        String tokenHash = sha256(token.trim());
        Long userId = userRepository.findValidUserIdByResetTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Reset token is invalid or has expired", Map.of("token", "Invalid or expired token")));

        userRepository.updatePasswordHash(userId, PasswordUtil.hash(newPassword));
        userRepository.markResetTokenUsed(tokenHash);
        if (emailService != null) {
            userRepository.findById(userId).ifPresent(u -> emailService.sendSecurityAlertEmail(
                    u,
                    "Password Reset Confirmed",
                    "Your RecycleConnect password was successfully changed. If you did not authorize this reset, contact support immediately."
            ));
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
