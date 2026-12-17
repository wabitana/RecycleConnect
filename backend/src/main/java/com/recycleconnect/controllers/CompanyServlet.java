package com.recycleconnect.controllers;

import com.recycleconnect.dto.CompanyUpdateDto;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.CompanyDocument;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/companies/*"})
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 10 * 1024 * 1024, maxRequestSize = 15 * 1024 * 1024)
public class CompanyServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireRole(req, UserRole.RECYCLING_COMPANY);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            Company company = registry(req).getCompanyService().getMyCompany(actor.getId());

            switch (path) {
                case "/me" -> JsonUtil.writeSuccess(resp, 200, "Company profile loaded", company);
                case "/verification-status" -> {
                    Map<String, Object> status = new LinkedHashMap<>();
                    status.put("companyId", company.getId());
                    status.put("companyName", company.getCompanyName());
                    status.put("verificationStatus", company.getVerificationStatus());
                    status.put("rejectionReason", company.getRejectionReason());
                    status.put("verifiedAt", company.getVerifiedAt());
                    status.put("documentCount", company.getDocuments() != null ? company.getDocuments().size() : 0);
                    JsonUtil.writeSuccess(resp, 200, "Company verification status", status);
                }
                default -> throw new NotFoundException("Company endpoint not found");
            }
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireRole(req, UserRole.RECYCLING_COMPANY);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";

            switch (path) {
                case "/register" -> {
                    CompanyUpdateDto body = JsonUtil.readBody(req, CompanyUpdateDto.class);
                    Company created = registry(req).getCompanyService()
                            .registerOrCreateCompanyProfile(actor.getId(), actor.getRole(), body);
                    JsonUtil.writeSuccess(resp, 201, "Company profile registered", created);
                }
                case "/documents" -> {
                    Part filePart = req.getPart("file");
                    if (filePart == null || filePart.getSize() <= 0) {
                        throw new BadRequestException("Verification document file is required");
                    }
                    String documentType = req.getParameter("documentType");
                    try (InputStream is = filePart.getInputStream()) {
                        CompanyDocument doc = registry(req).getCompanyService().uploadDocument(
                                actor.getId(),
                                actor.getRole(),
                                documentType,
                                filePart.getSubmittedFileName(),
                                filePart.getContentType(),
                                filePart.getSize(),
                                is
                        );
                        JsonUtil.writeSuccess(resp, 201, "Verification document uploaded successfully", doc);
                    }
                }
                default -> throw new NotFoundException("Company endpoint not found");
            }
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireRole(req, UserRole.RECYCLING_COMPANY);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if ("/me".equals(path)) {
                CompanyUpdateDto body = JsonUtil.readBody(req, CompanyUpdateDto.class);
                Company updated = registry(req).getCompanyService().updateMyCompany(actor.getId(), actor.getRole(), body);
                JsonUtil.writeSuccess(resp, 200, "Company profile updated successfully", updated);
                return;
            }
            throw new NotFoundException("Company endpoint not found");
        });
    }
}
