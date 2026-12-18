package com.recycleconnect.services;

import com.recycleconnect.dto.AdminDashboardDto;
import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.dto.PagedResponse;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.enums.AccountStatus;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.ReportStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.exceptions.ValidationException;
import com.recycleconnect.models.Announcement;
import com.recycleconnect.models.AuditLog;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialCategory;
import com.recycleconnect.models.MaterialRequest;
import com.recycleconnect.models.Report;
import com.recycleconnect.models.User;
import com.recycleconnect.repositories.AdminAnalyticsRepository;
import com.recycleconnect.repositories.AuditLogRepository;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.MaterialCategoryRepository;
import com.recycleconnect.repositories.MaterialRepository;
import com.recycleconnect.repositories.MaterialRequestRepository;
import com.recycleconnect.repositories.ReportRepository;
import com.recycleconnect.repositories.UserRepository;
import com.recycleconnect.utils.PasswordUtil;
import com.recycleconnect.validators.InputValidator;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AdminAnalyticsRepository analyticsRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final MaterialRepository materialRepository;
    private final MaterialCategoryRepository categoryRepository;
    private final MaterialRequestRepository requestRepository;
    private final ReportRepository reportRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;
    private EmailService emailService;
    private AuthService authService;

    public AdminService(AdminAnalyticsRepository analyticsRepository, UserRepository userRepository,
                        CompanyRepository companyRepository, MaterialRepository materialRepository,
                        MaterialCategoryRepository categoryRepository, MaterialRequestRepository requestRepository,
                        ReportRepository reportRepository, AuditLogRepository auditLogRepository,
                        NotificationService notificationService) {
        this.analyticsRepository = analyticsRepository;
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.materialRepository = materialRepository;
        this.categoryRepository = categoryRepository;
        this.requestRepository = requestRepository;
        this.reportRepository = reportRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
    }

    public void setEmailService(EmailService emailService) {
        this.emailService = emailService;
    }

    public void setAuthService(AuthService authService) {
        this.authService = authService;
    }

    public AdminDashboardDto getDashboardStats() {
        return analyticsRepository.loadDashboardStats();
    }

    public Map<String, Object> getPublicStats() {
        return analyticsRepository.loadPublicStats();
    }

    public PagedResponse<UserDto> listUsers(String search, String role, String status, int page, int pageSize) {
        return listUsers(search, role, status, null, "newest", page, pageSize);
    }

    public PagedResponse<UserDto> listUsers(String search, String role, String status, Boolean emailVerified,
                                            String sortBy, int page, int pageSize) {
        List<UserDto> items = userRepository.searchUsers(search, role, status, emailVerified, sortBy, page, pageSize)
                .stream().map(u -> {
                    UserDto dto = UserDto.fromUser(u);
                    if (u.getRole() == UserRole.RECYCLING_COMPANY) {
                        companyRepository.findByUserId(u.getId()).ifPresent(dto::withCompany);
                    }
                    return dto;
                }).toList();
        long total = userRepository.countUsers(search, role, status, emailVerified);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public Map<String, Long> getUserDirectoryCounts() {
        return userRepository.getDirectoryCounts();
    }

    public Map<String, Object> getUserFullDetails(long targetUserId) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        UserDto dto = UserDto.fromUser(user);
        Company company = null;
        if (user.getRole() == UserRole.RECYCLING_COMPANY) {
            company = companyRepository.findByUserId(user.getId()).orElse(null);
            dto.withCompany(company);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("user", dto);
        res.put("company", company);
        res.put("activitySummary", userRepository.loadUserActivitySummary(targetUserId));
        return res;
    }

    public UserDto createUserByAdmin(Map<String, Object> body, User admin, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        String fullName = str(body.get("fullName"));
        String email = str(body.get("email"));
        String password = str(body.get("password"));
        String city = str(body.get("city"));
        InputValidator.requireNonBlank(errors, "fullName", fullName, "Full name", 150);
        InputValidator.validateEmail(errors, "email", email);
        InputValidator.requireNonBlank(errors, "city", city, "City", 100);
        UserRole role = InputValidator.parseEnum(errors, "role", str(body.get("role")), UserRole.class, "Role");
        AccountStatus status = body.get("accountStatus") != null && !str(body.get("accountStatus")).isBlank()
                ? InputValidator.parseEnum(errors, "accountStatus", str(body.get("accountStatus")), AccountStatus.class, "Account status")
                : AccountStatus.ACTIVE;

        boolean autoGeneratedPassword = password == null || password.isBlank();
        if (autoGeneratedPassword) {
            password = "Rc@" + (100000 + RANDOM.nextInt(900000)) + "xA";
        } else {
            InputValidator.validatePassword(errors, "password", password);
        }

        if (role == UserRole.RECYCLING_COMPANY) {
            InputValidator.requireNonBlank(errors, "companyName", str(body.get("companyName")), "Company name", 180);
            InputValidator.requireNonBlank(errors, "registrationNumber", str(body.get("registrationNumber")), "Registration number", 100);
            InputValidator.requireNonBlank(errors, "businessAddress", str(body.get("businessAddress")), "Business address", 255);
            InputValidator.requireNonBlank(errors, "phone", str(body.get("phone")), "Phone", 40);
        }
        InputValidator.throwIfHasErrors(errors);

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("An account with this email already exists");
        }
        if (role == UserRole.RECYCLING_COMPANY &&
                companyRepository.existsByRegistrationNumber(str(body.get("registrationNumber")).trim(), null)) {
            throw new ConflictException("A recycling company with this registration number is already registered");
        }

        User user = new User();
        user.setRole(role);
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setPhone(InputValidator.clean(str(body.get("phone"))));
        user.setCity(city.trim());
        user.setRegion(InputValidator.clean(str(body.get("region"))));
        user.setCountry(str(body.get("country")) != null && !str(body.get("country")).isBlank() ? str(body.get("country")).trim() : "Ethiopia");
        user.setAddress(InputValidator.clean(str(body.get("address"))));
        user.setBio(InputValidator.clean(str(body.get("bio"))));
        user.setAccountStatus(status);
        user.setEmailVerified(body.get("emailVerified") instanceof Boolean b ? b : true);
        user.setTwoFactorEnabled(body.get("twoFactorEnabled") instanceof Boolean b && b);
        user.setEmailNotificationsEnabled(!(body.get("emailNotificationsEnabled") instanceof Boolean b) || b);

        User created = userRepository.create(user);
        Company createdCompany = null;
        if (role == UserRole.RECYCLING_COMPANY) {
            Company c = new Company();
            c.setUserId(created.getId());
            c.setCompanyName(str(body.get("companyName")).trim());
            c.setRegistrationNumber(str(body.get("registrationNumber")).trim());
            c.setBusinessAddress(str(body.get("businessAddress")).trim());
            c.setContactEmail(normalizedEmail);
            c.setPhoneNumber(str(body.get("phone")).trim());
            c.setCity(city.trim());
            c.setRegion(InputValidator.clean(str(body.get("region"))));
            c.setCountry(created.getCountry());
            c.setRepresentativeName(created.getFullName());
            c.setVerificationStatus(VerificationStatus.PENDING);
            createdCompany = companyRepository.create(c);
        }

        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_CREATED_USER", "USER", created.getId(),
                "Provisioned " + role.name() + " user " + created.getEmail(), ipAddress);

        boolean sendWelcome = !(body.get("sendWelcomeEmail") instanceof Boolean b) || b;
        if (sendWelcome && emailService != null) {
            emailService.sendNotificationEmail(
                    created.getId(),
                    "ACCOUNT_PROVISIONED",
                    "Your RecycleConnect Account Has Been Created",
                    "An administrator created a " + role.name().replace('_', ' ') + " account for you on RecycleConnect Ethiopia (" + created.getEmail() + "). "
                            + (autoGeneratedPassword ? "Temporary password: " + password + " (please reset after signing in)." : "Sign in using your configured password."),
                    "/login"
            );
        }
        return UserDto.fromUser(created).withCompany(createdCompany);
    }

    public UserDto updateUserByAdmin(long targetUserId, Map<String, Object> body, User admin, String ipAddress) {
        User existing = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        Map<String, String> errors = new LinkedHashMap<>();
        String fullName = str(body.get("fullName"));
        String email = str(body.get("email"));
        String city = str(body.get("city"));
        InputValidator.requireNonBlank(errors, "fullName", fullName, "Full name", 150);
        InputValidator.validateEmail(errors, "email", email);
        InputValidator.requireNonBlank(errors, "city", city, "City", 100);
        UserRole role = InputValidator.parseEnum(errors, "role", str(body.get("role")), UserRole.class, "Role");
        AccountStatus status = InputValidator.parseEnum(errors, "accountStatus", str(body.get("accountStatus")), AccountStatus.class, "Account status");
        InputValidator.throwIfHasErrors(errors);

        if (targetUserId == admin.getId() && (role != UserRole.ADMIN || status == AccountStatus.SUSPENDED)) {
            throw new BadRequestException("You cannot demote or suspend your own administrator account");
        }
        if (existing.getRole() == UserRole.ADMIN && (role != UserRole.ADMIN || status != AccountStatus.ACTIVE)
                && userRepository.countActiveAdmins() <= 1) {
            throw new BadRequestException("Cannot remove or deactivate the last active administrator account");
        }

        String normalizedEmail = email.trim().toLowerCase();
        var byEmail = userRepository.findByEmail(normalizedEmail);
        if (byEmail.isPresent() && !byEmail.get().getId().equals(targetUserId)) {
            throw new ConflictException("Another user already uses this email address");
        }

        boolean emailVerified = body.get("emailVerified") instanceof Boolean b ? b : existing.isEmailVerified();
        boolean twoFactor = body.get("twoFactorEnabled") instanceof Boolean b ? b : existing.isTwoFactorEnabled();
        boolean emailNotifs = body.get("emailNotificationsEnabled") instanceof Boolean b ? b : existing.isEmailNotificationsEnabled();

        userRepository.adminUpdateUser(
                targetUserId, role, fullName.trim(), normalizedEmail,
                InputValidator.clean(str(body.get("phone"))),
                city.trim(),
                InputValidator.clean(str(body.get("region"))),
                str(body.get("country")),
                InputValidator.clean(str(body.get("address"))),
                InputValidator.clean(str(body.get("bio"))),
                status, emailVerified, twoFactor, emailNotifs
        );

        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_UPDATED_USER", "USER", targetUserId,
                "Updated user " + normalizedEmail + " (role=" + role.name() + ", status=" + status.name() + ")", ipAddress);

        notificationService.notify(targetUserId, "ACCOUNT_UPDATED", "Your account was updated by an administrator",
                "Role: " + role.name() + ", Status: " + status.name() + ".", "USER", targetUserId);

        User updated = userRepository.findById(targetUserId).orElseThrow();
        UserDto dto = UserDto.fromUser(updated);
        if (updated.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(updated.getId()).ifPresent(dto::withCompany);
        }
        return dto;
    }

    public void deleteUserByAdmin(long targetUserId, User admin, String ipAddress) {
        if (targetUserId == admin.getId()) {
            throw new BadRequestException("You cannot delete your own administrator account");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (target.getRole() == UserRole.ADMIN && userRepository.countActiveAdmins() <= 1) {
            throw new BadRequestException("Cannot delete the last active administrator account");
        }
        if (userRepository.countUserTransactions(targetUserId) > 0) {
            throw new ConflictException("Cannot permanently delete user with transaction history. Suspend the account instead to preserve ESG and ledger integrity.");
        }
        userRepository.deleteUserSafely(targetUserId);
        auditLogRepository.log(admin.getId(), admin.getEmail(), "USER_DELETED", "USER", targetUserId,
                "Deleted user account " + target.getEmail(), ipAddress);
    }

    public UserDto adminSetEmailVerified(long targetUserId, boolean verified, User admin, String ipAddress) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        userRepository.setEmailVerified(targetUserId, verified);
        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_EMAIL_VERIFICATION_CHANGED", "USER", targetUserId,
                "Set emailVerified=" + verified + " for " + target.getEmail(), ipAddress);
        notificationService.notify(targetUserId, "EMAIL_VERIFICATION",
                verified ? "Email verified by administrator" : "Email verification reset",
                verified ? "An administrator marked your email as verified." : "Please re-verify your email address.", "USER", targetUserId);
        return UserDto.fromUser(userRepository.findById(targetUserId).orElseThrow());
    }

    public UserDto adminSetTwoFactor(long targetUserId, boolean enabled, User admin, String ipAddress) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        userRepository.setTwoFactorEnabled(targetUserId, enabled);
        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_2FA_CHANGED", "USER", targetUserId,
                "Set twoFactorEnabled=" + enabled + " for " + target.getEmail(), ipAddress);
        notificationService.notify(targetUserId, "SECURITY_ALERT",
                enabled ? "2FA Enabled by Administrator" : "2FA Disabled by Administrator",
                enabled ? "Email 2FA has been enabled on your account." : "Email 2FA was reset/disabled by an administrator.",
                "USER", targetUserId);
        return UserDto.fromUser(userRepository.findById(targetUserId).orElseThrow());
    }

    public String adminResetUserPassword(long targetUserId, String mode, String newPassword, User admin, String ipAddress) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if ("SEND_RESET_EMAIL".equalsIgnoreCase(mode)) {
            if (authService == null) {
                throw new IllegalStateException("AuthService unavailable");
            }
            authService.initiatePasswordReset(target.getEmail());
            auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_SENT_PASSWORD_RESET", "USER", targetUserId,
                    "Sent password reset email to " + target.getEmail(), ipAddress);
            return "Password reset instructions emailed to " + target.getEmail();
        }
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.validatePassword(errors, "newPassword", newPassword);
        InputValidator.throwIfHasErrors(errors);
        userRepository.updatePasswordHash(targetUserId, PasswordUtil.hash(newPassword));
        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_RESET_PASSWORD", "USER", targetUserId,
                "Administrator set a new password for " + target.getEmail(), ipAddress);
        if (emailService != null) {
            emailService.sendSecurityAlertEmail(target, "Password Updated by Administrator",
                    "An administrator reset the password for your RecycleConnect account. Contact support if you did not request this change.");
        }
        return "Password updated and user notified via email";
    }

    public void adminSendDirectEmailToUser(long targetUserId, String subject, String message, User admin, String ipAddress) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "subject", subject, "Subject", 200);
        InputValidator.requireNonBlank(errors, "message", message, "Message", 4000);
        InputValidator.throwIfHasErrors(errors);

        notificationService.notify(targetUserId, "ADMIN_DIRECT_MESSAGE", subject.trim(), message.trim(), "USER", targetUserId);
        auditLogRepository.log(admin.getId(), admin.getEmail(), "ADMIN_EMAILED_USER", "USER", targetUserId,
                "Sent direct notification & email (" + subject.trim() + ") to " + target.getEmail(), ipAddress);
    }

    public Map<String, Object> bulkUserAction(List<Long> userIds, String action, User admin, String ipAddress) {
        if (userIds == null || userIds.isEmpty()) {
            throw new BadRequestException("Select at least one user");
        }
        String normalizedAction = action != null ? action.trim().toUpperCase() : "";
        int processed = 0;
        int skipped = 0;
        List<String> notes = new ArrayList<>();

        for (Long uid : userIds) {
            if (uid == null) continue;
            try {
                switch (normalizedAction) {
                    case "ACTIVATE" -> {
                        updateUserStatus(uid, AccountStatus.ACTIVE, admin, ipAddress);
                        processed++;
                    }
                    case "SUSPEND" -> {
                        if (uid.equals(admin.getId())) {
                            skipped++;
                            notes.add("Skipped own admin account");
                        } else {
                            updateUserStatus(uid, AccountStatus.SUSPENDED, admin, ipAddress);
                            processed++;
                        }
                    }
                    case "VERIFY_EMAIL" -> {
                        adminSetEmailVerified(uid, true, admin, ipAddress);
                        processed++;
                    }
                    case "DISABLE_2FA" -> {
                        adminSetTwoFactor(uid, false, admin, ipAddress);
                        processed++;
                    }
                    case "DELETE" -> {
                        deleteUserByAdmin(uid, admin, ipAddress);
                        processed++;
                    }
                    default -> throw new BadRequestException("Unsupported bulk action: " + normalizedAction);
                }
            } catch (RuntimeException ex) {
                skipped++;
                notes.add("User #" + uid + ": " + ex.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("processedCount", processed);
        result.put("skippedCount", skipped);
        result.put("notes", notes);
        return result;
    }

    private String str(Object obj) {
        return obj != null ? obj.toString() : null;
    }

    public UserDto updateUserStatus(long targetUserId, AccountStatus status, User admin, String ipAddress) {
        if (targetUserId == admin.getId() && status == AccountStatus.SUSPENDED) {
            throw new BadRequestException("You cannot suspend your own administrator account");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        userRepository.updateStatus(targetUserId, status);

        auditLogRepository.log(admin.getId(), admin.getEmail(), "USER_STATUS_CHANGED", "USER", targetUserId,
                "Changed account status for " + target.getEmail() + " to " + status.name(), ipAddress);

        notificationService.notify(targetUserId, "ACCOUNT_STATUS", "Account status updated",
                "Your account status has been set to " + status.name() + " by an administrator.", "USER", targetUserId);

        return UserDto.fromUser(userRepository.findById(targetUserId).orElseThrow());
    }

    public PagedResponse<Company> listCompanies(String search, String status, int page, int pageSize) {
        List<Company> items = companyRepository.listCompanies(search, status, page, pageSize);
        long total = companyRepository.countCompanies(search, status);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public Company updateCompanyVerification(long companyId, VerificationStatus targetStatus, String reason,
                                             User admin, String ipAddress) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Recycling company not found"));

        if (targetStatus == VerificationStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new ValidationException("Rejection reason is required when rejecting a company",
                    Map.of("reason", "Please provide a clear reason for rejection"));
        }

        companyRepository.updateVerificationStatus(companyId, targetStatus, InputValidator.clean(reason), admin.getId());

        String actionName = switch (targetStatus) {
            case VERIFIED -> "COMPANY_APPROVED";
            case REJECTED -> "COMPANY_REJECTED";
            case SUSPENDED -> "COMPANY_SUSPENDED";
            default -> "COMPANY_REVIEW_UPDATED";
        };
        auditLogRepository.log(admin.getId(), admin.getEmail(), actionName, "COMPANY", companyId,
                "Updated company '" + company.getCompanyName() + "' verification status to " + targetStatus.name(), ipAddress);

        String msg = switch (targetStatus) {
            case VERIFIED -> "Congratulations! Your recycling company '" + company.getCompanyName() + "' is now verified and can submit bulk collection requests.";
            case REJECTED -> "Your verification application for '" + company.getCompanyName() + "' was rejected. Reason: " + reason;
            case UNDER_REVIEW -> "Your verification application for '" + company.getCompanyName() + "' is now under administrator review.";
            case SUSPENDED -> "Your company verification for '" + company.getCompanyName() + "' has been suspended. " + (reason != null ? reason : "");
            default -> "Company verification status updated to " + targetStatus.name();
        };

        notificationService.notify(company.getUserId(), "COMPANY_VERIFICATION_" + targetStatus.name(),
                "Company verification: " + targetStatus.name(), msg, "COMPANY", companyId);

        return companyRepository.findById(companyId).orElseThrow();
    }

    public PagedResponse<Material> listAllMaterials(MaterialFilter filter) {
        List<Material> items = materialRepository.search(filter, true);
        long total = materialRepository.count(filter, true);
        return new PagedResponse<>(items, filter.getPage(), filter.getPageSize(), total);
    }

    public Material moderateMaterial(long materialId, MaterialAvailability status, User admin, String ipAddress) {
        Material m = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material listing not found"));
        if (status != MaterialAvailability.AVAILABLE && status != MaterialAvailability.INACTIVE && status != MaterialAvailability.REMOVED) {
            throw new BadRequestException("Unsupported moderation status: " + status);
        }
        materialRepository.updateStatus(materialId, status);

        auditLogRepository.log(admin.getId(), admin.getEmail(), "MATERIAL_MODERATED", "MATERIAL", materialId,
                "Moderated material '" + m.getTitle() + "' to status " + status.name(), ipAddress);

        notificationService.notify(m.getOwnerId(), "MATERIAL_MODERATED", "Listing status updated",
                "Your listing '" + m.getTitle() + "' was updated to " + status.name() + " by an administrator.", "MATERIAL", materialId);

        return materialRepository.findById(materialId).orElseThrow();
    }

    public PagedResponse<MaterialRequest> listAllRequests(String status, String search, int page, int pageSize) {
        List<MaterialRequest> items = requestRepository.findAllForAdmin(status, search, page, pageSize);
        long total = requestRepository.countAllForAdmin(status, search);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public MaterialCategory createCategory(String name, String description, String iconName, User admin, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "name", name, "Category name", 100);
        InputValidator.throwIfHasErrors(errors);

        String slug = name.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        MaterialCategory created = categoryRepository.create(name.trim(), slug, InputValidator.clean(description), iconName);
        auditLogRepository.log(admin.getId(), admin.getEmail(), "CATEGORY_CREATED", "CATEGORY", created.getId(),
                "Created material category '" + created.getName() + "'", ipAddress);
        return created;
    }

    public MaterialCategory updateCategory(long id, String name, String description, String iconName, Boolean active, User admin, String ipAddress) {
        MaterialCategory existing = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "name", name, "Category name", 100);
        InputValidator.throwIfHasErrors(errors);

        String slug = name.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        boolean isActive = active != null ? active : existing.isActive();
        categoryRepository.update(id, name.trim(), slug, InputValidator.clean(description), iconName, isActive);

        auditLogRepository.log(admin.getId(), admin.getEmail(), "CATEGORY_UPDATED", "CATEGORY", id,
                "Updated material category '" + name.trim() + "' (active=" + isActive + ")", ipAddress);
        return categoryRepository.findById(id).orElseThrow();
    }

    public PagedResponse<Report> listReports(String status, int page, int pageSize) {
        List<Report> items = reportRepository.findAll(status, page, pageSize);
        long total = reportRepository.countAll(status);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public Report resolveReport(long reportId, ReportStatus status, String notes, User admin, String ipAddress) {
        Report existing = reportRepository.findById(reportId).orElseThrow(() -> new NotFoundException("Report not found"));
        reportRepository.updateResolution(reportId, status, InputValidator.clean(notes), admin.getId());
        auditLogRepository.log(admin.getId(), admin.getEmail(), "REPORT_UPDATED", "REPORT", reportId,
                "Updated report #" + reportId + " status to " + status.name(), ipAddress);
        notificationService.notify(existing.getReporterId(), "REPORT_" + status.name(),
                "Report #" + reportId + " " + status.name(),
                notes != null && !notes.isBlank()
                        ? "Administrator review outcome: " + notes
                        : "Your submitted report status was updated to " + status.name() + ".",
                "REPORT", reportId);
        return reportRepository.findById(reportId).orElseThrow();
    }

    public PagedResponse<AuditLog> listAuditLogs(String action, int page, int pageSize) {
        List<AuditLog> items = auditLogRepository.findPaged(action, page, pageSize);
        long total = auditLogRepository.count(action);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public Map<String, String> getSettings() {
        return analyticsRepository.getSettings();
    }

    public Map<String, String> updateSettings(Map<String, String> updates, User admin, String ipAddress) {
        if (updates == null || updates.isEmpty()) {
            throw new BadRequestException("Settings payload cannot be empty");
        }
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null) {
                analyticsRepository.upsertSetting(entry.getKey().trim(), entry.getValue().trim(), admin.getId());
            }
        }
        auditLogRepository.log(admin.getId(), admin.getEmail(), "SETTINGS_UPDATED", "SETTINGS", null,
                "Updated platform settings keys: " + String.join(", ", updates.keySet()), ipAddress);
        return analyticsRepository.getSettings();
    }

    public List<Announcement> listAnnouncements(boolean activeOnly) {
        return analyticsRepository.listAnnouncements(activeOnly);
    }

    public Announcement createAnnouncement(String title, String content, String audience, User admin, String ipAddress) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "title", title, "Title", 180);
        InputValidator.requireNonBlank(errors, "content", content, "Content", 2000);
        InputValidator.throwIfHasErrors(errors);

        Announcement created = analyticsRepository.createAnnouncement(title.trim(), content.trim(), audience, admin.getId());
        auditLogRepository.log(admin.getId(), admin.getEmail(), "ANNOUNCEMENT_CREATED", "ANNOUNCEMENT", created.getId(),
                "Published platform announcement: " + created.getTitle(), ipAddress);
        return created;
    }
}
