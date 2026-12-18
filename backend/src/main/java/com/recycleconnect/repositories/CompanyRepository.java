package com.recycleconnect.repositories;

import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.CompanyDocument;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CompanyRepository extends BaseRepository {
    public CompanyRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Company create(Company company) {
        try (Connection conn = getConnection()) {
            return create(conn, company);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to create company", ex);
        }
    }

    public Company create(Connection conn, Company company) throws SQLException {
        String sql = """
                INSERT INTO companies (
                    user_id, company_name, registration_number, description, business_address,
                    contact_email, phone_number, website, city, region, country, logo_url,
                    representative_name, representative_title, verification_status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, company.getUserId());
            ps.setString(2, company.getCompanyName());
            ps.setString(3, company.getRegistrationNumber());
            ps.setString(4, company.getDescription());
            ps.setString(5, company.getBusinessAddress());
            ps.setString(6, company.getContactEmail());
            ps.setString(7, company.getPhoneNumber());
            ps.setString(8, company.getWebsite());
            ps.setString(9, company.getCity());
            ps.setString(10, company.getRegion());
            ps.setString(11, company.getCountry() != null ? company.getCountry() : "Ethiopia");
            ps.setString(12, company.getLogoUrl());
            ps.setString(13, company.getRepresentativeName());
            ps.setString(14, company.getRepresentativeTitle());
            ps.setString(15, (company.getVerificationStatus() != null ? company.getVerificationStatus() : VerificationStatus.PENDING).name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    company.setId(keys.getLong(1));
                    company.setCreatedAt(Instant.now());
                    company.setUpdatedAt(Instant.now());
                    return company;
                }
                throw new SQLException("Creating company failed, no ID obtained");
            }
        }
    }

    public Optional<Company> findById(long id) {
        String sql = "SELECT * FROM companies WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Company c = mapRow(rs);
                    c.setDocuments(findDocumentsByCompanyId(conn, c.getId()));
                    return Optional.of(c);
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load company by id", ex);
        }
    }

    public Optional<Company> findByUserId(long userId) {
        String sql = "SELECT * FROM companies WHERE user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Company c = mapRow(rs);
                    c.setDocuments(findDocumentsByCompanyId(conn, c.getId()));
                    return Optional.of(c);
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to load company by user id", ex);
        }
    }

    public boolean existsByRegistrationNumber(String regNo, Long excludeCompanyId) {
        String sql = excludeCompanyId == null
                ? "SELECT 1 FROM companies WHERE LOWER(registration_number) = LOWER(?)"
                : "SELECT 1 FROM companies WHERE LOWER(registration_number) = LOWER(?) AND id <> ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, regNo);
            if (excludeCompanyId != null) {
                ps.setLong(2, excludeCompanyId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to check registration number", ex);
        }
    }

    public void update(Company company) {
        String sql = """
                UPDATE companies
                SET company_name = ?, registration_number = ?, description = ?, business_address = ?,
                    contact_email = ?, phone_number = ?, website = ?, city = ?, region = ?, country = ?,
                    representative_name = ?, representative_title = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, company.getCompanyName());
            ps.setString(2, company.getRegistrationNumber());
            ps.setString(3, company.getDescription());
            ps.setString(4, company.getBusinessAddress());
            ps.setString(5, company.getContactEmail());
            ps.setString(6, company.getPhoneNumber());
            ps.setString(7, company.getWebsite());
            ps.setString(8, company.getCity());
            ps.setString(9, company.getRegion());
            ps.setString(10, company.getCountry());
            ps.setString(11, company.getRepresentativeName());
            ps.setString(12, company.getRepresentativeTitle());
            ps.setLong(13, company.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update company profile", ex);
        }
    }

    public void updateVerificationStatus(long companyId, VerificationStatus status, String reason, long adminId) {
        String sql = """
                UPDATE companies
                SET verification_status = ?, rejection_reason = ?, verified_by = ?,
                    verified_at = CASE WHEN ? = 'VERIFIED' THEN CURRENT_TIMESTAMP ELSE verified_at END,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, reason);
            ps.setLong(3, adminId);
            ps.setString(4, status.name());
            ps.setLong(5, companyId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to update company verification status", ex);
        }
    }

    public CompanyDocument addDocument(CompanyDocument doc) {
        String sql = """
                INSERT INTO company_documents (company_id, document_type, original_filename, stored_filename, content_type, file_size, storage_provider, uploaded_by, review_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, doc.getCompanyId());
            ps.setString(2, doc.getDocumentType());
            ps.setString(3, doc.getOriginalFilename());
            ps.setString(4, doc.getStoredFilename());
            ps.setString(5, doc.getContentType());
            ps.setLong(6, doc.getFileSize());
            ps.setString(7, doc.getStorageProvider());
            ps.setLong(8, doc.getUploadedBy());
            ps.setString(9, "PENDING");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    doc.setId(keys.getLong(1));
                    doc.setReviewStatus("PENDING");
                    doc.setCreatedAt(Instant.now());
                    return doc;
                }
                throw new SQLException("Failed to store company document");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to add company document", ex);
        }
    }

    public Optional<CompanyDocument> findDocumentByStoredFilename(String storedFilename) {
        String sql = "SELECT * FROM company_documents WHERE stored_filename = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, storedFilename);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDocument(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to look up company document", ex);
        }
    }

    public List<Company> listCompanies(String search, String status, int page, int pageSize) {
        StringBuilder sql = new StringBuilder("SELECT * FROM companies WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, status);
        sql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<Company> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Company c = mapRow(rs);
                    c.setDocuments(findDocumentsByCompanyId(conn, c.getId()));
                    list.add(c);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to list companies", ex);
        }
    }

    public long countCompanies(String search, String status) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM companies WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, status);
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to count companies", ex);
        }
    }

    private List<CompanyDocument> findDocumentsByCompanyId(Connection conn, long companyId) throws SQLException {
        String sql = "SELECT * FROM company_documents WHERE company_id = ? ORDER BY created_at DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, companyId);
            List<CompanyDocument> docs = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    docs.add(mapDocument(rs));
                }
            }
            return docs;
        }
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String search, String status) {
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(company_name) LIKE LOWER(?) OR LOWER(registration_number) LIKE LOWER(?) OR LOWER(city) LIKE LOWER(?)) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND verification_status = ? ");
            params.add(status.trim().toUpperCase());
        }
    }

    private Company mapRow(ResultSet rs) throws SQLException {
        Company c = new Company();
        c.setId(rs.getLong("id"));
        c.setUserId(rs.getLong("user_id"));
        c.setCompanyName(rs.getString("company_name"));
        c.setRegistrationNumber(rs.getString("registration_number"));
        c.setDescription(rs.getString("description"));
        c.setBusinessAddress(rs.getString("business_address"));
        c.setContactEmail(rs.getString("contact_email"));
        c.setPhoneNumber(rs.getString("phone_number"));
        c.setWebsite(rs.getString("website"));
        c.setCity(rs.getString("city"));
        c.setRegion(rs.getString("region"));
        c.setCountry(rs.getString("country"));
        c.setLogoUrl(rs.getString("logo_url"));
        c.setRepresentativeName(rs.getString("representative_name"));
        c.setRepresentativeTitle(rs.getString("representative_title"));
        c.setVerificationStatus(VerificationStatus.valueOf(rs.getString("verification_status")));
        c.setRejectionReason(rs.getString("rejection_reason"));
        c.setVerifiedBy(getLongOrNull(rs, "verified_by"));
        c.setVerifiedAt(getInstant(rs, "verified_at"));
        c.setCreatedAt(getInstant(rs, "created_at"));
        c.setUpdatedAt(getInstant(rs, "updated_at"));
        return c;
    }

    private CompanyDocument mapDocument(ResultSet rs) throws SQLException {
        CompanyDocument doc = new CompanyDocument();
        doc.setId(rs.getLong("id"));
        doc.setCompanyId(rs.getLong("company_id"));
        doc.setDocumentType(rs.getString("document_type"));
        doc.setOriginalFilename(rs.getString("original_filename"));
        doc.setStoredFilename(rs.getString("stored_filename"));
        doc.setContentType(rs.getString("content_type"));
        doc.setFileSize(rs.getLong("file_size"));
        doc.setStorageProvider(rs.getString("storage_provider"));
        doc.setUploadedBy(rs.getLong("uploaded_by"));
        doc.setReviewStatus(rs.getString("review_status"));
        doc.setReviewNotes(rs.getString("review_notes"));
        doc.setCreatedAt(getInstant(rs, "created_at"));
        return doc;
    }
}
