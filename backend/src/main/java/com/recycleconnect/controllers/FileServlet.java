package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.CompanyDocument;
import com.recycleconnect.models.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@WebServlet(urlPatterns = {"/api/files/*"})
public class FileServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.startsWith("/materials/")) {
                String filename = path.substring("/materials/".length());
                Path file = registry(req).getFileStorageService().resolve("materials", filename);
                String mime = Files.probeContentType(file);
                resp.setContentType(mime != null ? mime : "application/octet-stream");
                resp.setHeader("Cache-Control", "public, max-age=86400");
                Files.copy(file, resp.getOutputStream());
                return;
            }

            if (path.startsWith("/company-docs/")) {
                User actor = requireAuth(req);
                String filename = path.substring("/company-docs/".length());
                CompanyDocument doc = registry(req).getCompanyService()
                        .authorizeDocumentAccess(actor.getId(), actor.getRole(), filename);
                Path file = registry(req).getFileStorageService().resolve("company-docs", filename);
                resp.setContentType(doc.getContentType());
                resp.setHeader("Content-Disposition", "inline; filename=\"" + doc.getOriginalFilename() + "\"");
                Files.copy(file, resp.getOutputStream());
                return;
            }

            throw new NotFoundException("File not found");
        } catch (Throwable ex) {
            com.recycleconnect.utils.JsonUtil.writeError(resp, ex);
        }
    }
}
