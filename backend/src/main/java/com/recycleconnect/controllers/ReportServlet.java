package com.recycleconnect.controllers;

import com.recycleconnect.models.Report;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/reports"})
public class ReportServlet extends BaseServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            @SuppressWarnings("unchecked")
            Map<String, Object> body = JsonUtil.readBody(req, Map.class);
            String targetType = body.get("targetType") != null ? body.get("targetType").toString() : null;
            Long targetId = body.get("targetId") instanceof Number n ? n.longValue() : null;
            String reason = body.get("reason") != null ? body.get("reason").toString() : null;
            String details = body.get("details") != null ? body.get("details").toString() : null;

            Report created = registry(req).getReportService()
                    .submitReport(actor.getId(), targetType, targetId, reason, details);
            JsonUtil.writeSuccess(resp, 201, "Report submitted for administrator review", created);
        });
    }
}
