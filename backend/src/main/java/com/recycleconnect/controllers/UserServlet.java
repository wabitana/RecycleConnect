package com.recycleconnect.controllers;

import com.recycleconnect.dto.ProfileUpdateRequest;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/api/users/*"})
public class UserServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if ("/me".equals(path)) {
                User current = requireAuth(req);
                UserDto dto = registry(req).getAuthService().getCurrentUser(current.getId());
                JsonUtil.writeSuccess(resp, 200, "Profile loaded", dto);
                return;
            }
            if (path.matches("^/\\d+$")) {
                long targetId = parseIdSegment(path.substring(1), "user ID");
                JsonUtil.writeSuccess(resp, 200, "User profile",
                        registry(req).getUserService().getPublicProfile(targetId));
                return;
            }
            throw new NotFoundException("User endpoint not found");
        });
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if ("/me".equals(path)) {
                User current = requireAuth(req);
                ProfileUpdateRequest body = JsonUtil.readBody(req, ProfileUpdateRequest.class);
                UserDto updated = registry(req).getUserService().updateProfile(current.getId(), body);
                JsonUtil.writeSuccess(resp, 200, "Profile updated successfully", updated);
                return;
            }
            throw new NotFoundException("User endpoint not found");
        });
    }
}
