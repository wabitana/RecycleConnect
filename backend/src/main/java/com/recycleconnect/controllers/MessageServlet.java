package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Message;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/conversations", "/api/conversations/*"})
public class MessageServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.isEmpty() || "/".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "Conversations loaded",
                        registry(req).getMessageService().listUserConversations(actor.getId()));
                return;
            }
            if (path.matches("^/\\d+/messages$")) {
                long convId = parseIdSegment(path.split("/")[1], "conversation ID");
                JsonUtil.writeSuccess(resp, 200, "Messages loaded",
                        registry(req).getMessageService().getMessages(convId, actor.getId(), actor.getRole()));
                return;
            }
            throw new NotFoundException("Messaging endpoint not found");
        });
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            if (path.matches("^/\\d+/messages$")) {
                long convId = parseIdSegment(path.split("/")[1], "conversation ID");
                @SuppressWarnings("unchecked")
                Map<String, String> body = JsonUtil.readBody(req, Map.class);
                Message sent = registry(req).getMessageService()
                        .sendMessage(convId, actor.getId(), actor.getRole(), body.get("body"));
                JsonUtil.writeSuccess(resp, 201, "Message sent", sent);
                return;
            }
            throw new NotFoundException("Messaging endpoint not found");
        });
    }
}
