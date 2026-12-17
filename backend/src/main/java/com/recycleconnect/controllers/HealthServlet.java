package com.recycleconnect.controllers;

import com.recycleconnect.config.DataSourceProvider;
import com.recycleconnect.config.ServiceRegistry;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/health"})
public class HealthServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ServiceRegistry reg = registry(req);
        boolean dbUp = reg != null && DataSourceProvider.isHealthy(reg.getDataSource());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", dbUp ? "UP" : "DEGRADED");
        payload.put("database", dbUp ? "CONNECTED" : "DISCONNECTED");
        payload.put("environment", reg != null ? reg.getAppConfig().getAppEnv() : "unknown");
        payload.put("timestamp", Instant.now().toString());
        JsonUtil.writeSuccess(resp, dbUp ? 200 : 503, dbUp ? "Service is healthy" : "Database connection degraded", payload);
    }
}
