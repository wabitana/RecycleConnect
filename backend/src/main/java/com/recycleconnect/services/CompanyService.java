package com.recycleconnect.services;

import com.recycleconnect.dto.CompanyUpdateDto;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.CompanyDocument;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.utils.FileStorageService;
import com.recycleconnect.validators.InputValidator;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;

public class CompanyService {
    private final DataSource dataSource;
    private final CompanyRepository companyRepository;
    private final FileStorageService fileStorageService;

    public CompanyService(DataSource dataSource, CompanyRepository companyRepository, FileStorageService fileStorageService) {
        this.dataSource = dataSource;
        this.companyRepository = companyRepository;
        this.fileStorageService = fileStorageService;
    }

    public Company getMyCompany(long userId) {
        return companyRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Company profile not found"));
    }

    public Company registerOrCreateCompanyProfile(long userId, UserRole role, CompanyUpdateDto dto) {
        if (role != UserRole.RECYCLING_COMPANY) {
            throw new ForbiddenException("Only recycling company accounts can register a company profile");
        }
        if (companyRepository.findByUserId(userId).isPresent()) {
            throw new ConflictException("Company profile already exists for this user");
        }
        validateCompanyFields(dto, null);

        Company c = new Company();
        c.setUserId(userId);
        applyFields(c, dto);
        c.setVerificationStatus(VerificationStatus.PENDING);

        try (Connection conn = dataSource.getConnection()) {
            return companyRepository.create(conn, c);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create company profile", ex);
        }
    }

    public Company updateMyCompany(long userId, UserRole role, CompanyUpdateDto dto) {
        if (role != UserRole.RECYCLING_COMPANY) {
            throw new ForbiddenException("Only recycling company accounts can update company profiles");
        }
        Company existing = getMyCompany(userId);
        validateCompanyFields(dto, existing.getId());
        applyFields(existing, dto);
        companyRepository.update(existing);
        return getMyCompany(userId);
    }

    public CompanyDocument uploadDocument(long userId, UserRole role, String documentType,
                                          String originalFilename, String contentType, long size, InputStream data) {
        if (role != UserRole.RECYCLING_COMPANY) {
            throw new ForbiddenException("Only recycling companies can upload verification documents");
        }
        Company company = getMyCompany(userId);
        if (documentType == null || documentType.isBlank()) {
            documentType = "BUSINESS_LICENSE";
        }
        InputValidator.validateDocumentContentType(contentType);
        FileStorageService.StoredFile stored = fileStorageService.save("company-docs", originalFilename, contentType, size, data);

        CompanyDocument doc = new CompanyDocument();
        doc.setCompanyId(company.getId());
        doc.setDocumentType(documentType.trim().toUpperCase());
        doc.setOriginalFilename(stored.originalFilename());
        doc.setStoredFilename(stored.storedFilename());
        doc.setContentType(stored.contentType());
        doc.setFileSize(stored.size());
        doc.setStorageProvider(stored.provider());
        doc.setUploadedBy(userId);
        return companyRepository.addDocument(doc);
    }

    public CompanyDocument authorizeDocumentAccess(long actorId, UserRole actorRole, String storedFilename) {
        CompanyDocument doc = companyRepository.findDocumentByStoredFilename(storedFilename)
                .orElseThrow(() -> new NotFoundException("Verification document not found"));
        if (actorRole == UserRole.ADMIN) {
            return doc;
        }
        Company company = companyRepository.findById(doc.getCompanyId())
                .orElseThrow(() -> new NotFoundException("Company not found"));
        if (!company.getUserId().equals(actorId)) {
            throw new ForbiddenException("You are not authorized to access this verification document");
        }
        return doc;
    }

    private void validateCompanyFields(CompanyUpdateDto dto, Long excludeCompanyId) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "companyName", dto.getCompanyName(), "Company name", 180);
        InputValidator.requireNonBlank(errors, "registrationNumber", dto.getRegistrationNumber(), "Registration number", 100);
        InputValidator.requireNonBlank(errors, "businessAddress", dto.getBusinessAddress(), "Business address", 255);
        InputValidator.validateEmail(errors, "contactEmail", dto.getContactEmail());
        InputValidator.requireNonBlank(errors, "phoneNumber", dto.getPhoneNumber(), "Phone number", 40);
        InputValidator.requireNonBlank(errors, "city", dto.getCity(), "City", 100);
        InputValidator.throwIfHasErrors(errors);

        if (companyRepository.existsByRegistrationNumber(dto.getRegistrationNumber().trim(), excludeCompanyId)) {
            throw new ConflictException("A company with this registration number already exists");
        }
    }

    private void applyFields(Company c, CompanyUpdateDto dto) {
        c.setCompanyName(dto.getCompanyName().trim());
        c.setRegistrationNumber(dto.getRegistrationNumber().trim());
        c.setDescription(InputValidator.clean(dto.getDescription()));
        c.setBusinessAddress(dto.getBusinessAddress().trim());
        c.setContactEmail(dto.getContactEmail().trim().toLowerCase());
        c.setPhoneNumber(dto.getPhoneNumber().trim());
        c.setWebsite(InputValidator.clean(dto.getWebsite()));
        c.setCity(dto.getCity().trim());
        c.setRegion(InputValidator.clean(dto.getRegion()));
        c.setCountry(dto.getCountry() != null && !dto.getCountry().isBlank() ? dto.getCountry().trim() : "Ethiopia");
        c.setRepresentativeName(InputValidator.clean(dto.getRepresentativeName()));
        c.setRepresentativeTitle(InputValidator.clean(dto.getRepresentativeTitle()));
    }
}
