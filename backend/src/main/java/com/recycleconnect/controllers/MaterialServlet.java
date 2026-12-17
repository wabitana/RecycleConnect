package com.recycleconnect.controllers;

import com.recycleconnect.dto.MaterialCreateRequest;
import com.recycleconnect.dto.MaterialFilter;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialImage;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = {"/api/materials", "/api/materials/*"})
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 10 * 1024 * 1024, maxRequestSize = 30 * 1024 * 1024)
public class MaterialServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.isEmpty() || "/".equals(path)) {
                MaterialFilter filter = new MaterialFilter();
                filter.setSearch(req.getParameter("search"));
                filter.setCategoryId(getLongParam(req, "categoryId"));
                filter.setCity(req.getParameter("city"));
                filter.setMinPrice(getDecimalParam(req, "minPrice"));
                filter.setMaxPrice(getDecimalParam(req, "maxPrice"));
                filter.setMinQuantity(getDecimalParam(req, "minQuantity"));
                filter.setQuality(req.getParameter("quality"));
                filter.setPricingType(req.getParameter("pricingType"));
                filter.setAvailabilityStatus(req.getParameter("availabilityStatus"));
                if ("true".equalsIgnoreCase(req.getParameter("featured"))) {
                    filter.setFeatured(true);
                }
                filter.setSortBy(req.getParameter("sortBy"));
                filter.setPage(getIntParam(req, "page", 1));
                filter.setPageSize(getIntParam(req, "pageSize", 12));
                JsonUtil.writeSuccess(resp, 200, "Materials loaded",
                        registry(req).getMaterialService().searchPublicMaterials(filter));
                return;
            }
            if ("/categories".equals(path)) {
                boolean activeOnly = !"false".equalsIgnoreCase(req.getParameter("activeOnly"));
                JsonUtil.writeSuccess(resp, 200, "Categories loaded",
                        registry(req).getMaterialService().getCategories(activeOnly));
                return;
            }
            if ("/my-listings".equals(path)) {
                User user = requireRole(req, UserRole.MATERIAL_OWNER, UserRole.ADMIN);
                int page = getIntParam(req, "page", 1);
                int pageSize = getIntParam(req, "pageSize", 12);
                JsonUtil.writeSuccess(resp, 200, "My material listings",
                        registry(req).getMaterialService().getOwnerListings(user.getId(), page, pageSize));
                return;
            }
            if (path.matches("^/\\d+$")) {
                long id = parseIdSegment(path.substring(1), "material ID");
                User actor = currentUser(req);
                Material m = registry(req).getMaterialService().getMaterialDetails(
                        id,
                        actor != null ? actor.getId() : null,
                        actor != null ? actor.getRole() : null,
                        true
                );
                JsonUtil.writeSuccess(resp, 200, "Material details", m);
                return;
            }
            throw new NotFoundException("Material endpoint not found");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            User actor = requireRole(req, UserRole.MATERIAL_OWNER, UserRole.ADMIN);
            if (path.isEmpty() || "/".equals(path)) {
                MaterialCreateRequest body = JsonUtil.readBody(req, MaterialCreateRequest.class);
                Material created = registry(req).getMaterialService().createMaterial(actor.getId(), actor.getRole(), body);
                JsonUtil.writeSuccess(resp, 201, "Material created successfully", created);
                return;
            }
            if (path.matches("^/\\d+/images$")) {
                long materialId = parseIdSegment(path.split("/")[1], "material ID");
                List<MaterialImage> uploaded = new ArrayList<>();
                boolean hasPart = false;
                for (Part part : req.getParts()) {
                    if ("images".equals(part.getName()) || "image".equals(part.getName()) || "file".equals(part.getName())) {
                        if (part.getSize() <= 0) {
                            continue;
                        }
                        hasPart = true;
                        try (InputStream is = part.getInputStream()) {
                            MaterialImage img = registry(req).getMaterialService().addImage(
                                    materialId,
                                    actor.getId(),
                                    actor.getRole(),
                                    part.getSubmittedFileName(),
                                    part.getContentType(),
                                    part.getSize(),
                                    is,
                                    uploaded.isEmpty() && "true".equalsIgnoreCase(req.getParameter("primary"))
                            );
                            uploaded.add(img);
                        }
                    }
                }
                if (!hasPart) {
                    throw new BadRequestException("At least one image file is required");
                }
                JsonUtil.writeSuccess(resp, 201, "Material images uploaded successfully", uploaded);
                return;
            }
            throw new NotFoundException("Material endpoint not found");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            User actor = requireRole(req, UserRole.MATERIAL_OWNER, UserRole.ADMIN);
            if (path.matches("^/\\d+$")) {
                long id = parseIdSegment(path.substring(1), "material ID");
                MaterialCreateRequest body = JsonUtil.readBody(req, MaterialCreateRequest.class);
                Material updated = registry(req).getMaterialService().updateMaterial(id, actor.getId(), actor.getRole(), body);
                JsonUtil.writeSuccess(resp, 200, "Material updated successfully", updated);
                return;
            }
            throw new NotFoundException("Material endpoint not found");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            User actor = requireRole(req, UserRole.MATERIAL_OWNER, UserRole.ADMIN);
            if (path.matches("^/\\d+$")) {
                long id = parseIdSegment(path.substring(1), "material ID");
                registry(req).getMaterialService().deleteMaterial(id, actor.getId(), actor.getRole());
                JsonUtil.writeSuccess(resp, 200, "Material removed successfully", null);
                return;
            }
            if (path.matches("^/\\d+/images/\\d+$")) {
                String[] parts = path.split("/");
                long materialId = parseIdSegment(parts[1], "material ID");
                long imageId = parseIdSegment(parts[3], "image ID");
                registry(req).getMaterialService().deleteImage(materialId, imageId, actor.getId(), actor.getRole());
                JsonUtil.writeSuccess(resp, 200, "Image deleted successfully", null);
                return;
            }
            throw new NotFoundException("Material endpoint not found");
        });
    }
}
