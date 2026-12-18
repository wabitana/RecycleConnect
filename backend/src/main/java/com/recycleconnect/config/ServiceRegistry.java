package com.recycleconnect.config;

import com.recycleconnect.repositories.AdminAnalyticsRepository;
import com.recycleconnect.repositories.AuditLogRepository;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.ContactAndEmailRepository;
import com.recycleconnect.repositories.ConversationRepository;
import com.recycleconnect.repositories.EcosystemRepository;
import com.recycleconnect.repositories.MaterialCategoryRepository;
import com.recycleconnect.repositories.MaterialRepository;
import com.recycleconnect.repositories.MaterialRequestRepository;
import com.recycleconnect.repositories.MessageRepository;
import com.recycleconnect.repositories.NotificationRepository;
import com.recycleconnect.repositories.ReportRepository;
import com.recycleconnect.repositories.TransactionRepository;
import com.recycleconnect.repositories.UserRepository;
import com.recycleconnect.services.AdminService;
import com.recycleconnect.services.AuthService;
import com.recycleconnect.services.CompanyService;
import com.recycleconnect.services.EcosystemService;
import com.recycleconnect.services.EmailService;
import com.recycleconnect.services.MaterialRequestService;
import com.recycleconnect.services.MaterialService;
import com.recycleconnect.services.MessageService;
import com.recycleconnect.services.NotificationService;
import com.recycleconnect.services.ReportService;
import com.recycleconnect.services.UserService;
import com.recycleconnect.utils.FileStorageService;
import com.recycleconnect.utils.LocalFileStorageService;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.nio.file.Path;

public class ServiceRegistry implements AutoCloseable {
    public static final String CONTEXT_ATTR = "RC_SERVICE_REGISTRY";

    private final AppConfig appConfig;
    private final DataSource dataSource;
    private final FileStorageService fileStorageService;

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final MaterialCategoryRepository categoryRepository;
    private final MaterialRepository materialRepository;
    private final MaterialRequestRepository requestRepository;
    private final TransactionRepository transactionRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final ReportRepository reportRepository;
    private final AuditLogRepository auditLogRepository;
    private final AdminAnalyticsRepository analyticsRepository;
    private final EcosystemRepository ecosystemRepository;
    private final ContactAndEmailRepository contactAndEmailRepository;

    private final EmailService emailService;
    private final NotificationService notificationService;
    private final AuthService authService;
    private final UserService userService;
    private final MaterialService materialService;
    private final MaterialRequestService materialRequestService;
    private final CompanyService companyService;
    private final MessageService messageService;
    private final ReportService reportService;
    private final AdminService adminService;
    private final EcosystemService ecosystemService;

    public ServiceRegistry(AppConfig appConfig, DataSource dataSource) {
        this.appConfig = appConfig;
        this.dataSource = dataSource;
        this.fileStorageService = new LocalFileStorageService(
                Path.of(appConfig.getUploadDirectory()),
                appConfig.getMaxUploadBytes()
        );

        this.userRepository = new UserRepository(dataSource);
        this.companyRepository = new CompanyRepository(dataSource);
        this.categoryRepository = new MaterialCategoryRepository(dataSource);
        this.materialRepository = new MaterialRepository(dataSource);
        this.requestRepository = new MaterialRequestRepository(dataSource);
        this.transactionRepository = new TransactionRepository(dataSource);
        this.conversationRepository = new ConversationRepository(dataSource);
        this.messageRepository = new MessageRepository(dataSource);
        this.notificationRepository = new NotificationRepository(dataSource);
        this.reportRepository = new ReportRepository(dataSource);
        this.auditLogRepository = new AuditLogRepository(dataSource);
        this.analyticsRepository = new AdminAnalyticsRepository(dataSource);
        this.ecosystemRepository = new EcosystemRepository(dataSource);
        this.contactAndEmailRepository = new ContactAndEmailRepository(dataSource);

        this.emailService = new EmailService(appConfig, contactAndEmailRepository);
        this.notificationService = new NotificationService(notificationRepository, emailService);
        this.authService = new AuthService(dataSource, userRepository, companyRepository, auditLogRepository, appConfig, emailService);
        this.userService = new UserService(userRepository, companyRepository);
        this.materialService = new MaterialService(materialRepository, categoryRepository, fileStorageService,
                notificationService, contactAndEmailRepository, emailService);
        this.ecosystemService = new EcosystemService(
                ecosystemRepository, materialRepository, requestRepository, companyRepository,
                notificationService, auditLogRepository);
        this.ecosystemService.setEmailDependencies(emailService, contactAndEmailRepository, appConfig);
        this.materialRequestService = new MaterialRequestService(
                dataSource, materialRepository, requestRepository, companyRepository,
                transactionRepository, conversationRepository, notificationService, ecosystemRepository, ecosystemService);
        this.companyService = new CompanyService(dataSource, companyRepository, fileStorageService);
        this.messageService = new MessageService(conversationRepository, messageRepository, notificationService);
        this.reportService = new ReportService(reportRepository);
        this.adminService = new AdminService(
                analyticsRepository, userRepository, companyRepository, materialRepository,
                categoryRepository, requestRepository, reportRepository, auditLogRepository, notificationService);
        this.adminService.setEmailService(emailService);
        this.adminService.setAuthService(authService);
    }

    public EcosystemRepository getEcosystemRepository() { return ecosystemRepository; }
    public EcosystemService getEcosystemService() { return ecosystemService; }
    public ContactAndEmailRepository getContactAndEmailRepository() { return contactAndEmailRepository; }
    public EmailService getEmailService() { return emailService; }

    public AppConfig getAppConfig() { return appConfig; }
    public DataSource getDataSource() { return dataSource; }
    public FileStorageService getFileStorageService() { return fileStorageService; }
    public UserRepository getUserRepository() { return userRepository; }
    public CompanyRepository getCompanyRepository() { return companyRepository; }
    public MaterialCategoryRepository getCategoryRepository() { return categoryRepository; }
    public MaterialRepository getMaterialRepository() { return materialRepository; }
    public MaterialRequestRepository getRequestRepository() { return requestRepository; }
    public TransactionRepository getTransactionRepository() { return transactionRepository; }
    public ConversationRepository getConversationRepository() { return conversationRepository; }
    public MessageRepository getMessageRepository() { return messageRepository; }
    public NotificationRepository getNotificationRepository() { return notificationRepository; }
    public ReportRepository getReportRepository() { return reportRepository; }
    public AuditLogRepository getAuditLogRepository() { return auditLogRepository; }
    public AdminAnalyticsRepository getAnalyticsRepository() { return analyticsRepository; }

    public NotificationService getNotificationService() { return notificationService; }
    public AuthService getAuthService() { return authService; }
    public UserService getUserService() { return userService; }
    public MaterialService getMaterialService() { return materialService; }
    public MaterialRequestService getMaterialRequestService() { return materialRequestService; }
    public CompanyService getCompanyService() { return companyService; }
    public MessageService getMessageService() { return messageService; }
    public ReportService getReportService() { return reportService; }
    public AdminService getAdminService() { return adminService; }

    @Override
    public void close() {
        emailService.close();
        if (dataSource instanceof HikariDataSource hds) {
            hds.close();
        }
    }
}
