package com.recycleconnect.services;

import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Report;
import com.recycleconnect.repositories.ReportRepository;
import com.recycleconnect.validators.InputValidator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class ReportService {
    private static final Set<String> VALID_TARGETS = Set.of("MATERIAL", "USER", "COMPANY", "REQUEST");
    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public Report submitReport(long reporterId, String targetType, Long targetId, String reason, String details) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (targetType == null || !VALID_TARGETS.contains(targetType.trim().toUpperCase())) {
            errors.put("targetType", "Target type must be MATERIAL, USER, COMPANY, or REQUEST");
        }
        if (targetId == null || targetId <= 0) {
            errors.put("targetId", "Target ID is required");
        }
        InputValidator.requireNonBlank(errors, "reason", reason, "Reason", 120);
        InputValidator.requireNonBlank(errors, "details", details, "Details", 2000);
        InputValidator.throwIfHasErrors(errors);

        return reportRepository.create(reporterId, targetType.trim().toUpperCase(), targetId, reason.trim(), details.trim());
    }

    public Report getReport(long id) {
        return reportRepository.findById(id).orElseThrow(() -> new NotFoundException("Report not found"));
    }
}
