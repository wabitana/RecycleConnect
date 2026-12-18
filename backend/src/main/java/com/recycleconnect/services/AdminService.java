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
import com.recycleconnect.validators.InputValidator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminService {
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

    public AdminDashboardDto getDashboardStats() {
        return analyticsRepository.loadDashboardStats();
    }

    public Map<String, Object> getPublicStats() {
        return analyticsRepository.loadPublicStats();
    }

    public PagedResponse<UserDto> listUsers(String search, String role, String status, int page, int pageSize) {
        List<UserDto> items = userRepository.searchUsers(search, role, status, page, pageSize)
                .stream().map(UserDto::fromUser).toList();
        long total = userRepository.countUsers(search, role, status);
        return new PagedResponse<>(items, page, pageSize, total);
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
