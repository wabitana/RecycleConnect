package com.recycleconnect.controllers;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.User;
import com.recycleconnect.utils.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/ecosystem/*"})
public class EcosystemServlet extends BaseServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var eco = registry(req).getEcosystemService();

            if ("/benchmarks".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "Commodity spot price benchmarks", eco.listBenchmarks());
                return;
            }
            if ("/wanted".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "Wanted material requests",
                        eco.listWanted(req.getParameter("city"), getLongParam(req, "categoryId"), req.getParameter("status")));
                return;
            }
            if ("/leaderboard".equals(path)) {
                JsonUtil.writeSuccess(resp, 200, "Sustainability leaderboard", eco.getLeaderboard());
                return;
            }
            if (path.matches("^/passports/\\d+$")) {
                long materialId = parseIdSegment(path.split("/")[2], "material ID");
                JsonUtil.writeSuccess(resp, 200, "Material resource passport", eco.getPassport(materialId));
                return;
            }
            if (path.matches("^/users/\\d+/reviews$")) {
                long targetUserId = parseIdSegment(path.split("/")[2], "user ID");
                JsonUtil.writeSuccess(resp, 200, "User reviews", eco.getUserReviews(targetUserId));
                return;
            }

            User actor = requireAuth(req);
            switch (path) {
                case "/watchlist" -> JsonUtil.writeSuccess(resp, 200, "Saved materials", eco.listWatchlist(actor.getId()));
                case "/saved-searches" -> JsonUtil.writeSuccess(resp, 200, "Saved searches", eco.listSavedSearches(actor.getId()));
                case "/schedules" -> JsonUtil.writeSuccess(resp, 200, "Pickup schedules", eco.listSchedules(actor.getId(), actor.getRole()));
                case "/manifests" -> JsonUtil.writeSuccess(resp, 200, "Digital manifests", eco.listMyManifests(actor.getId()));
                case "/impact" -> JsonUtil.writeSuccess(resp, 200, "ESG impact & eco-rewards", eco.getMyImpact(actor.getId()));
                case "/smart-matches" -> JsonUtil.writeSuccess(resp, 200, "Smart material matches", eco.getSmartMatches(actor.getId(), actor.getRole()));
                case "/company/branches" -> JsonUtil.writeSuccess(resp, 200, "Company branches", eco.listMyBranches(actor.getId(), actor.getRole()));
                case "/company/fleet" -> JsonUtil.writeSuccess(resp, 200, "Company fleet vehicles", eco.listMyFleet(actor.getId(), actor.getRole()));
                case "/webhooks" -> JsonUtil.writeSuccess(resp, 200, "Webhooks", eco.listMyWebhooks(actor.getId()));
                case "/support-tickets" -> JsonUtil.writeSuccess(resp, 200, "Support tickets", eco.listMyTickets(actor.getId()));
                default -> {
                    if (path.matches("^/requests/\\d+/counter-offers$")) {
                        long reqId = parseIdSegment(path.split("/")[2], "request ID");
                        JsonUtil.writeSuccess(resp, 200, "Counter offers", eco.listCounterOffers(reqId, actor.getId(), actor.getRole()));
                        return;
                    }
                    throw new NotFoundException("Ecosystem endpoint not found");
                }
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var eco = registry(req).getEcosystemService();

            if (path.matches("^/passports/\\d+$")) {
                long materialId = parseIdSegment(path.split("/")[2], "material ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Resource passport saved", eco.upsertPassport(materialId, actor.getId(), actor.getRole(), body));
                return;
            }
            if ("/wanted".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Wanted material request published", eco.createWanted(actor.getId(), actor.getRole(), body));
                return;
            }
            if (path.matches("^/wanted/\\d+/offers$")) {
                long wantedId = parseIdSegment(path.split("/")[2], "wanted request ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Supply offer submitted", eco.submitOfferToWanted(wantedId, actor.getId(), actor.getRole(), body));
                return;
            }
            if (path.matches("^/watchlist/\\d+$")) {
                long materialId = parseIdSegment(path.split("/")[2], "material ID");
                eco.addToWatchlist(actor.getId(), materialId);
                JsonUtil.writeSuccess(resp, 201, "Material saved to watchlist", null);
                return;
            }
            if ("/saved-searches".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Search alert saved", eco.createSavedSearch(actor.getId(), body));
                return;
            }
            if ("/schedules".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Pickup schedule created", eco.createSchedule(actor.getId(), actor.getRole(), body));
                return;
            }
            if (path.matches("^/requests/\\d+/counter-offers$")) {
                long reqId = parseIdSegment(path.split("/")[2], "request ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Counter-offer submitted", eco.createCounterOffer(reqId, actor.getId(), actor.getRole(), body));
                return;
            }
            if ("/reviews".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Review submitted", eco.submitReview(actor.getId(), body));
                return;
            }
            if ("/company/branches".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Branch added", eco.createBranch(actor.getId(), actor.getRole(), body));
                return;
            }
            if ("/company/fleet".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Fleet vehicle added", eco.createFleetVehicle(actor.getId(), actor.getRole(), body));
                return;
            }
            if ("/webhooks".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Webhook registered", eco.createWebhook(actor.getId(), actor.getRole(), body));
                return;
            }
            if ("/support-tickets".equals(path)) {
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 201, "Support ticket submitted", eco.createTicket(actor.getId(), body));
                return;
            }
            throw new NotFoundException("Ecosystem endpoint not found");
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var eco = registry(req).getEcosystemService();

            if (path.matches("^/offers/\\d+/(accept|decline)$")) {
                String[] parts = path.split("/");
                long offerId = parseIdSegment(parts[2], "offer ID");
                boolean accept = "accept".equals(parts[3]);
                JsonUtil.writeSuccess(resp, 200, "Offer updated", eco.respondOffer(offerId, actor.getId(), actor.getRole(), accept));
                return;
            }
            if (path.matches("^/schedules/\\d+/status$")) {
                long id = parseIdSegment(path.split("/")[2], "schedule ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                String status = body.get("status") != null ? body.get("status").toString() : "PAUSED";
                JsonUtil.writeSuccess(resp, 200, "Schedule updated", eco.updateScheduleStatus(id, actor.getId(), actor.getRole(), status));
                return;
            }
            if (path.matches("^/manifests/\\d+/owner-sign$")) {
                long reqId = parseIdSegment(path.split("/")[2], "request ID");
                Map<String, Object> body = req.getContentLengthLong() > 0 ? JsonUtil.readBody(req, Map.class) : Map.of();
                String notes = body.get("notes") != null ? body.get("notes").toString() : null;
                JsonUtil.writeSuccess(resp, 200, "Owner handoff signed", eco.signOwnerManifest(reqId, actor.getId(), actor.getRole(), notes));
                return;
            }
            if (path.matches("^/manifests/\\d+/collector-handoff$")) {
                long reqId = parseIdSegment(path.split("/")[2], "request ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Collector handoff recorded", eco.recordCollectorHandoff(reqId, actor.getId(), actor.getRole(), body));
                return;
            }
            if (path.matches("^/manifests/\\d+/weighbridge$")) {
                long reqId = parseIdSegment(path.split("/")[2], "request ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                JsonUtil.writeSuccess(resp, 200, "Weighbridge ticket recorded", eco.recordWeighbridge(reqId, actor.getId(), actor.getRole(), body));
                return;
            }
            if (path.matches("^/counter-offers/\\d+/(accept|reject)$")) {
                String[] parts = path.split("/");
                long id = parseIdSegment(parts[2], "counter-offer ID");
                boolean accept = "accept".equals(parts[3]);
                JsonUtil.writeSuccess(resp, 200, "Counter-offer updated", eco.respondCounterOffer(id, actor.getId(), actor.getRole(), accept));
                return;
            }
            if (path.matches("^/company/fleet/\\d+/status$")) {
                long id = parseIdSegment(path.split("/")[3], "vehicle ID");
                Map<String, Object> body = JsonUtil.readBody(req, Map.class);
                String status = body.get("status") != null ? body.get("status").toString() : "AVAILABLE";
                eco.updateFleetStatus(id, actor.getId(), actor.getRole(), status);
                JsonUtil.writeSuccess(resp, 200, "Vehicle status updated", null);
                return;
            }
            if (path.matches("^/webhooks/\\d+/toggle$")) {
                long id = parseIdSegment(path.split("/")[2], "webhook ID");
                eco.toggleWebhook(id, actor.getId());
                JsonUtil.writeSuccess(resp, 200, "Webhook toggled", null);
                return;
            }
            throw new NotFoundException("Ecosystem endpoint not found");
        });
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handle(resp, () -> {
            User actor = requireAuth(req);
            String path = req.getPathInfo() != null ? req.getPathInfo() : "";
            var eco = registry(req).getEcosystemService();

            if (path.matches("^/watchlist/\\d+$")) {
                long materialId = parseIdSegment(path.split("/")[2], "material ID");
                eco.removeFromWatchlist(actor.getId(), materialId);
                JsonUtil.writeSuccess(resp, 200, "Removed from watchlist", null);
                return;
            }
            if (path.matches("^/saved-searches/\\d+$")) {
                long id = parseIdSegment(path.split("/")[2], "saved search ID");
                eco.deleteSavedSearch(id, actor.getId());
                JsonUtil.writeSuccess(resp, 200, "Saved search removed", null);
                return;
            }
            throw new NotFoundException("Ecosystem endpoint not found");
        });
    }
}
