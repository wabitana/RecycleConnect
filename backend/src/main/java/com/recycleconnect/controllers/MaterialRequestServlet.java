package com.recycleconnect.controllers;

import com.recycleconnect.dto.RequestActionDto;
import com.recycleconnect.dto.RequestCreateDto;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.MaterialRequest;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/api/requests", "/api/requests/*"})
public class MaterialRequestServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            int page = getIntParam(req, "page", 1);
            int pageSize = getIntParam(req, "pageSize", 20);
            String status = req.getParameter("status");

            if ("/my-requests".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "Submitted requests",
                        registry(req).getMaterialRequestService().getMyRequests(actor.getId(), status, page, pageSize));
                return;
            }
            if ("/incoming".equals(path)) {
                requireRole(req, UserRole.MATERIAL_OWNER, UserRole.ADMIN);
                JsonUtil.writeSuccess(resp, 200, "Incoming requests",
                        registry(req).getMaterialRequestService().getIncomingRequests(actor.getId(), status, page, pageSize));
                return;
            }
            if ("/transactions".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "User transactions",
                        registry(req).getMaterialRequestService().getUserTransactions(actor.getId()));
                return;
            }
            if (path.matches("^/\\d+$")) {
                long id = parseIdSegment(path.substring(1), "request ID");
                JsonUtil.writeSuccess(resp, 200, "Request details",
                        registry(req).getMaterialRequestService().getRequestDetails(id, actor.getId(), actor.getRole()));
                return;
            }
            throw new NotFoundException("Request endpoint not found");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireRole(req, UserRole.INDIVIDUAL_COLLECTOR, UserRole.RECYCLING_COMPANY);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.isEmpty() || "/".equals(path)) {
                RequestCreateDto body = JsonUtil.readBody(req, RequestCreateDto.class);
                MaterialRequest created = registry(req).getMaterialRequestService()
                        .createRequest(actor.getId(), actor.getRole(), body);
                JsonUtil.writeSuccess(resp, 201, "Material request submitted successfully", created);
                return;
            }
            throw new NotFoundException("Request endpoint not found");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (!path.matches("^/\\d+/(accept|reject|ready|complete|cancel)$")) {
                throw new NotFoundException("Request action endpoint not found");
            }
            String[] parts = path.split("/");
            long requestId = parseIdSegment(parts[1], "request ID");
            String actionName = parts[2];

            RequestActionDto body = new RequestActionDto();
            if (req.getContentLengthLong() > 0) {
                body = JsonUtil.readBody(req, RequestActionDto.class);
            }

            var service = registry(req).getMaterialRequestService();
            MaterialRequest updated = switch (actionName) {
                case "accept" -> service.acceptRequest(requestId, actor.getId(), actor.getRole(), body);
                case "reject" -> service.rejectRequest(requestId, actor.getId(), actor.getRole(), body);
                case "ready" -> service.markReadyForCollection(requestId, actor.getId(), actor.getRole(), body);
                case "complete" -> service.completeCollection(requestId, actor.getId(), actor.getRole(), body);
                case "cancel" -> service.cancelRequest(requestId, actor.getId(), actor.getRole(), body);
                default -> throw new NotFoundException("Unsupported request action");
            };
            JsonUtil.writeSuccess(resp, 200, "Request updated to " + updated.getStatus().name(), updated);
        });
    }
}
