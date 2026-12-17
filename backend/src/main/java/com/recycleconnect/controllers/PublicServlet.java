package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/api/public/*"})
public class PublicServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            switch (path) {
                case "/stats" -> JsonUtil.writeSuccess(resp, 200, "Platform statistics",
                        registry(req).getAdminService().getPublicStats());
                case "/announcements" -> JsonUtil.writeSuccess(resp, 200, "Active announcements",
                        registry(req).getAdminService().listAnnouncements(true));
                default -> throw new NotFoundException("Public endpoint not found");
            }
        });
    }
}
