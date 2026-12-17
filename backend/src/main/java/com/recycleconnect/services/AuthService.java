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

    public AuthService(DataSource dataSource, UserRepository userRepository, CompanyRepository companyRepository,
                       AuditLogRepository auditLogRepository, AppConfig appConfig) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.auditLogRepository = auditLogRepository;
        this.appConfig = appConfig;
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

        userRepository.updateLastLogin(user.getId());
        auditLogRepository.log(user.getId(), user.getEmail(), "USER_LOGIN", "USER", user.getId(),
                "Successful user login", ipAddress);

        UserDto dto = UserDto.fromUser(user);
        if (user.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(user.getId()).ifPresent(dto::withCompany);
        }
        return dto;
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
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        String tokenHash = sha256(token);
        userRepository.createPasswordResetToken(user.getId(), tokenHash, Instant.now().plus(30, ChronoUnit.MINUTES));
        if ("development".equalsIgnoreCase(appConfig.getAppEnv())
                || "test".equalsIgnoreCase(appConfig.getAppEnv())) {
            log.info("Development/test password reset token generated for {}: {}", user.getEmail(), token);
            return token;
        }
        // Production hook: send via configured SMTP/email provider (not exposed over API)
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
