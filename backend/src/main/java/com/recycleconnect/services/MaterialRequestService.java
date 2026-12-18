package com.recycleconnect.services;

import com.recycleconnect.dto.PagedResponse;
import com.recycleconnect.dto.RequestActionDto;
import com.recycleconnect.dto.RequestCreateDto;
import com.recycleconnect.enums.MaterialAvailability;
import com.recycleconnect.enums.RequestStatus;
import com.recycleconnect.enums.RequestType;
import com.recycleconnect.enums.TransactionStatus;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.enums.VerificationStatus;
import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.ConflictException;
import com.recycleconnect.exceptions.ForbiddenException;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.Company;
import com.recycleconnect.models.Material;
import com.recycleconnect.models.MaterialRequest;
import com.recycleconnect.models.Transaction;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.ConversationRepository;
import com.recycleconnect.repositories.EcosystemRepository;
import com.recycleconnect.repositories.MaterialRepository;
import com.recycleconnect.repositories.MaterialRequestRepository;
import com.recycleconnect.repositories.TransactionRepository;
import com.recycleconnect.validators.InputValidator;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MaterialRequestService {
    private final DataSource dataSource;
    private final MaterialRepository materialRepository;
    private final MaterialRequestRepository requestRepository;
    private final CompanyRepository companyRepository;
    private final TransactionRepository transactionRepository;
    private final ConversationRepository conversationRepository;
    private final NotificationService notificationService;
    private final EcosystemRepository ecosystemRepository;
    private final EcosystemService ecosystemService;

    public MaterialRequestService(DataSource dataSource, MaterialRepository materialRepository,
                                  MaterialRequestRepository requestRepository, CompanyRepository companyRepository,
                                  TransactionRepository transactionRepository, ConversationRepository conversationRepository,
                                  NotificationService notificationService, EcosystemRepository ecosystemRepository,
                                  EcosystemService ecosystemService) {
        this.dataSource = dataSource;
        this.materialRepository = materialRepository;
        this.requestRepository = requestRepository;
        this.companyRepository = companyRepository;
        this.transactionRepository = transactionRepository;
        this.conversationRepository = conversationRepository;
        this.notificationService = notificationService;
        this.ecosystemRepository = ecosystemRepository;
        this.ecosystemService = ecosystemService;
    }

    public MaterialRequest createRequest(long requesterId, UserRole requesterRole, RequestCreateDto dto) {
        if (requesterRole != UserRole.INDIVIDUAL_COLLECTOR && requesterRole != UserRole.RECYCLING_COMPANY) {
            throw new ForbiddenException("Only individual collectors or verified recycling companies can submit material requests");
        }

        Map<String, String> errors = new LinkedHashMap<>();
        if (dto.getMaterialId() == null) {
            errors.put("materialId", "Material ID is required");
        }
        InputValidator.validatePositiveAmount(errors, "requestedQuantity", dto.getRequestedQuantity(), "Requested quantity");
        RequestType reqType = InputValidator.parseEnum(errors, "requestType", dto.getRequestType(), RequestType.class, "Request type");
        BigDecimal proposedPrice = dto.getProposedPrice() != null ? dto.getProposedPrice() : BigDecimal.ZERO;
        InputValidator.validateNonNegativeAmount(errors, "proposedPrice", proposedPrice, "Proposed price");
        InputValidator.throwIfHasErrors(errors);

        Long companyId = null;
        if (requesterRole == UserRole.RECYCLING_COMPANY) {
            Company company = companyRepository.findByUserId(requesterId)
                    .orElseThrow(() -> new ForbiddenException("Company profile not found"));
            if (company.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ForbiddenException("Your recycling company must be verified by an administrator before submitting collection requests. Current status: " + company.getVerificationStatus());
            }
            companyId = company.getId();
        }

        String currency = InputValidator.normalizeCurrency(dto.getCurrency());

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Material material = materialRepository.findById(dto.getMaterialId())
                        .orElseThrow(() -> new NotFoundException("Material listing not found"));
                if (material.getOwnerId().equals(requesterId)) {
                    throw new BadRequestException("You cannot request your own material listing");
                }
                if (material.getAvailabilityStatus() != MaterialAvailability.AVAILABLE
                        && material.getAvailabilityStatus() != MaterialAvailability.PARTIALLY_RESERVED) {
                    throw new ConflictException("This material listing is not currently available for requests");
                }
                if (dto.getRequestedQuantity().compareTo(material.getAvailableQuantity()) > 0) {
                    throw new ConflictException("Requested quantity (" + dto.getRequestedQuantity() + " " + material.getUnit()
                            + ") exceeds available quantity (" + material.getAvailableQuantity() + " " + material.getUnit() + ")");
                }

                MaterialRequest req = new MaterialRequest();
                req.setMaterialId(material.getId());
                req.setRequesterId(requesterId);
                req.setCompanyId(companyId);
                req.setRequestedQuantity(dto.getRequestedQuantity());
                req.setProposedPrice(proposedPrice);
                req.setCurrency(currency);
                req.setRequestType(reqType);
                req.setMessage(InputValidator.clean(dto.getMessage()));

                MaterialRequest created = requestRepository.create(conn, req);
                conversationRepository.createIfNotExists(conn, created.getId(), material.getId(), material.getOwnerId(), requesterId);

                notificationService.notifyInTransaction(
                        conn,
                        material.getOwnerId(),
                        "REQUEST_RECEIVED",
                        "New request for " + material.getTitle(),
                        "You received a " + reqType.name().toLowerCase() + " request for " + dto.getRequestedQuantity() + " " + material.getUnit() + ".",
                        "REQUEST",
                        created.getId()
                );
                notificationService.notifyInTransaction(
                        conn,
                        requesterId,
                        "REQUEST_SUBMITTED",
                        "Request submitted: " + material.getTitle(),
                        "Your " + reqType.name().toLowerCase() + " request for " + dto.getRequestedQuantity() + " " + material.getUnit() + " has been sent to the material owner.",
                        "REQUEST",
                        created.getId()
                );

                conn.commit();
                return requestRepository.findById(created.getId()).orElse(created);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to submit material request", ex);
        }
    }

    public MaterialRequest acceptRequest(long requestId, long actorId, UserRole actorRole, RequestActionDto action) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                MaterialRequest req = requestRepository.findByIdForUpdate(conn, requestId)
                        .orElseThrow(() -> new NotFoundException("Material request not found"));

                if (!req.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
                    throw new ForbiddenException("Only the material owner can accept this request");
                }
                if (!req.getStatus().canTransitionTo(RequestStatus.ACCEPTED)) {
                    throw new ConflictException("Cannot accept request in status " + req.getStatus());
                }

                // Lock material row to prevent concurrent over-allocation
                Material material = materialRepository.findByIdForUpdate(conn, req.getMaterialId())
                        .orElseThrow(() -> new NotFoundException("Material listing not found"));

                if (material.getAvailabilityStatus() != MaterialAvailability.AVAILABLE
                        && material.getAvailabilityStatus() != MaterialAvailability.PARTIALLY_RESERVED) {
                    throw new ConflictException("Material listing is no longer available (" + material.getAvailabilityStatus() + ")");
                }

                if (material.getAvailableQuantity().compareTo(req.getRequestedQuantity()) < 0) {
                    throw new ConflictException("Insufficient available quantity. Available: "
                            + material.getAvailableQuantity() + " " + material.getUnit()
                            + ", Requested: " + req.getRequestedQuantity() + " " + material.getUnit());
                }

                BigDecimal newAvailable = material.getAvailableQuantity().subtract(req.getRequestedQuantity());
                BigDecimal newReserved = material.getReservedQuantity().add(req.getRequestedQuantity());
                MaterialAvailability nextMaterialStatus = newAvailable.compareTo(BigDecimal.ZERO) == 0
                        ? MaterialAvailability.RESERVED
                        : MaterialAvailability.PARTIALLY_RESERVED;

                materialRepository.updateQuantitiesAndStatus(conn, material.getId(), newAvailable, newReserved, nextMaterialStatus);

                String notes = action != null ? InputValidator.clean(action.getNotes()) : null;
                Instant scheduledAt = parseOptionalInstant(action != null ? action.getScheduledAt() : null);
                requestRepository.updateTransition(conn, requestId, RequestStatus.ACCEPTED, notes, scheduledAt);

                Transaction tx = new Transaction();
                tx.setRequestId(req.getId());
                tx.setMaterialId(material.getId());
                tx.setOwnerId(material.getOwnerId());
                tx.setCollectorId(req.getRequesterId());
                tx.setCompanyId(req.getCompanyId());
                tx.setQuantity(req.getRequestedQuantity());
                tx.setUnit(material.getUnit());
                tx.setAgreedPrice(req.getProposedPrice());
                tx.setCurrency(req.getCurrency());
                tx.setTransactionStatus(TransactionStatus.RESERVED);
                tx.setNotes(notes);
                transactionRepository.create(conn, tx);

                conversationRepository.createIfNotExists(conn, req.getId(), material.getId(), material.getOwnerId(), req.getRequesterId());
                if (ecosystemService != null) {
                    ecosystemService.ensureManifestOnAccept(conn, req.getId());
                }

                notificationService.notifyInTransaction(
                        conn,
                        req.getRequesterId(),
                        "REQUEST_ACCEPTED",
                        "Request accepted: " + material.getTitle(),
                        "Your request for " + req.getRequestedQuantity() + " " + material.getUnit() + " has been accepted and reserved.",
                        "REQUEST",
                        req.getId()
                );

                conn.commit();
                return requestRepository.findById(requestId).orElseThrow();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to accept request", ex);
        }
    }

    public MaterialRequest rejectRequest(long requestId, long actorId, UserRole actorRole, RequestActionDto action) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                MaterialRequest req = requestRepository.findByIdForUpdate(conn, requestId)
                        .orElseThrow(() -> new NotFoundException("Material request not found"));
                if (!req.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
                    throw new ForbiddenException("Only the material owner can reject this request");
                }
                if (!req.getStatus().canTransitionTo(RequestStatus.REJECTED)) {
                    throw new ConflictException("Cannot reject request in status " + req.getStatus());
                }

                String notes = action != null ? InputValidator.clean(action.getNotes()) : null;
                requestRepository.updateTransition(conn, requestId, RequestStatus.REJECTED, notes, null);

                notificationService.notifyInTransaction(
                        conn,
                        req.getRequesterId(),
                        "REQUEST_REJECTED",
                        "Request rejected: " + req.getMaterialTitle(),
                        notes != null ? "Your request was rejected: " + notes : "Your material request was declined by the owner.",
                        "REQUEST",
                        req.getId()
                );

                conn.commit();
                return requestRepository.findById(requestId).orElseThrow();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to reject request", ex);
        }
    }

    public MaterialRequest markReadyForCollection(long requestId, long actorId, UserRole actorRole, RequestActionDto action) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                MaterialRequest req = requestRepository.findByIdForUpdate(conn, requestId)
                        .orElseThrow(() -> new NotFoundException("Material request not found"));
                if (!req.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
                    throw new ForbiddenException("Only the material owner can mark collection ready");
                }
                if (!req.getStatus().canTransitionTo(RequestStatus.READY_FOR_COLLECTION)) {
                    throw new ConflictException("Request must be ACCEPTED before marking READY_FOR_COLLECTION (current: " + req.getStatus() + ")");
                }

                String notes = action != null ? InputValidator.clean(action.getNotes()) : null;
                Instant scheduledAt = parseOptionalInstant(action != null ? action.getScheduledAt() : null);
                requestRepository.updateTransition(conn, requestId, RequestStatus.READY_FOR_COLLECTION, notes, scheduledAt);
                transactionRepository.updateStatusByRequestId(conn, requestId, TransactionStatus.READY_FOR_COLLECTION, notes);

                notificationService.notifyInTransaction(
                        conn,
                        req.getRequesterId(),
                        "COLLECTION_READY",
                        "Ready for collection: " + req.getMaterialTitle(),
                        "The material owner marked your request as ready for collection.",
                        "REQUEST",
                        req.getId()
                );

                conn.commit();
                return requestRepository.findById(requestId).orElseThrow();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to mark collection ready", ex);
        }
    }

    public MaterialRequest completeCollection(long requestId, long actorId, UserRole actorRole, RequestActionDto action) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                MaterialRequest req = requestRepository.findByIdForUpdate(conn, requestId)
                        .orElseThrow(() -> new NotFoundException("Material request not found"));
                if (!req.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
                    throw new ForbiddenException("Only the material owner can confirm completed collection");
                }
                if (!req.getStatus().canTransitionTo(RequestStatus.COMPLETED)) {
                    throw new ConflictException("Request must be READY_FOR_COLLECTION before completion (current: " + req.getStatus() + ")");
                }

                Material material = materialRepository.findByIdForUpdate(conn, req.getMaterialId())
                        .orElseThrow(() -> new NotFoundException("Material listing not found"));

                BigDecimal newReserved = material.getReservedQuantity().subtract(req.getRequestedQuantity());
                if (newReserved.compareTo(BigDecimal.ZERO) < 0) {
                    newReserved = BigDecimal.ZERO;
                }
                MaterialAvailability nextStatus = material.getAvailabilityStatus();
                if (material.getAvailableQuantity().compareTo(BigDecimal.ZERO) == 0 && newReserved.compareTo(BigDecimal.ZERO) == 0) {
                    nextStatus = MaterialAvailability.COMPLETED;
                } else if (newReserved.compareTo(BigDecimal.ZERO) == 0) {
                    nextStatus = MaterialAvailability.AVAILABLE;
                }
                materialRepository.updateQuantitiesAndStatus(conn, material.getId(), material.getAvailableQuantity(), newReserved, nextStatus);

                String notes = action != null ? InputValidator.clean(action.getNotes()) : null;
                requestRepository.updateTransition(conn, requestId, RequestStatus.COMPLETED, notes, null);
                transactionRepository.updateStatusByRequestId(conn, requestId, TransactionStatus.COMPLETED, notes);
                if (ecosystemService != null && ecosystemRepository != null) {
                    long txId = ecosystemRepository.getCompletedTransactionIdByRequest(conn, requestId);
                    ecosystemService.issueImpactAndRewardsOnComplete(conn, req, material, txId);
                }

                notificationService.notifyInTransaction(
                        conn,
                        req.getRequesterId(),
                        "COLLECTION_COMPLETED",
                        "Collection completed: " + req.getMaterialTitle(),
                        "Your collection of " + req.getRequestedQuantity() + " " + req.getMaterialUnit() + " is marked completed and your ESG Impact Certificate + Eco-Points have been issued.",
                        "REQUEST",
                        req.getId()
                );
                notificationService.notifyInTransaction(
                        conn,
                        req.getOwnerId(),
                        "COLLECTION_COMPLETED",
                        "Collection confirmed & ESG certificate issued: " + req.getMaterialTitle(),
                        "Completed recovery of " + req.getRequestedQuantity() + " " + req.getMaterialUnit() + ". Your ESG Impact Certificate and Eco-Points are ready.",
                        "REQUEST",
                        req.getId()
                );

                conn.commit();
                return requestRepository.findById(requestId).orElseThrow();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to complete collection", ex);
        }
    }

    public MaterialRequest cancelRequest(long requestId, long actorId, UserRole actorRole, RequestActionDto action) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                MaterialRequest req = requestRepository.findByIdForUpdate(conn, requestId)
                        .orElseThrow(() -> new NotFoundException("Material request not found"));

                boolean isRequester = req.getRequesterId().equals(actorId);
                boolean isOwner = req.getOwnerId().equals(actorId);
                boolean isAdmin = actorRole == UserRole.ADMIN;

                if (!isRequester && !isOwner && !isAdmin) {
                    throw new ForbiddenException("You do not have permission to cancel this request");
                }
                if (!req.getStatus().canTransitionTo(RequestStatus.CANCELLED)) {
                    throw new ConflictException("Request in status " + req.getStatus() + " cannot be cancelled");
                }
                // Requester may cancel PENDING or ACCEPTED (before READY_FOR_COLLECTION); Owner/Admin may also cancel READY_FOR_COLLECTION
                if (isRequester && !isOwner && !isAdmin && req.getStatus() == RequestStatus.READY_FOR_COLLECTION) {
                    throw new ForbiddenException("Cannot cancel a request already marked ready for collection; contact the material owner or support");
                }

                boolean wasReserved = req.getStatus() == RequestStatus.ACCEPTED || req.getStatus() == RequestStatus.READY_FOR_COLLECTION;
                if (wasReserved) {
                    Material material = materialRepository.findByIdForUpdate(conn, req.getMaterialId())
                            .orElseThrow(() -> new NotFoundException("Material listing not found"));
                    BigDecimal restoredAvailable = material.getAvailableQuantity().add(req.getRequestedQuantity());
                    BigDecimal reducedReserved = material.getReservedQuantity().subtract(req.getRequestedQuantity());
                    if (reducedReserved.compareTo(BigDecimal.ZERO) < 0) {
                        reducedReserved = BigDecimal.ZERO;
                    }
                    MaterialAvailability restoredStatus = reducedReserved.compareTo(BigDecimal.ZERO) > 0
                            ? MaterialAvailability.PARTIALLY_RESERVED
                            : MaterialAvailability.AVAILABLE;
                    materialRepository.updateQuantitiesAndStatus(conn, material.getId(), restoredAvailable, reducedReserved, restoredStatus);
                    transactionRepository.updateStatusByRequestId(conn, requestId, TransactionStatus.CANCELLED,
                            action != null ? InputValidator.clean(action.getNotes()) : "Cancelled");
                }

                String notes = action != null ? InputValidator.clean(action.getNotes()) : null;
                requestRepository.updateTransition(conn, requestId, RequestStatus.CANCELLED, notes, null);

                long notifyTarget = isRequester ? req.getOwnerId() : req.getRequesterId();
                notificationService.notifyInTransaction(
                        conn,
                        notifyTarget,
                        "REQUEST_CANCELLED",
                        "Request cancelled: " + req.getMaterialTitle(),
                        "Request #" + req.getId() + " (" + req.getRequestedQuantity() + " " + req.getMaterialUnit() + ") was cancelled.",
                        "REQUEST",
                        req.getId()
                );

                conn.commit();
                return requestRepository.findById(requestId).orElseThrow();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to cancel request", ex);
        }
    }

    public MaterialRequest getRequestDetails(long requestId, long actorId, UserRole actorRole) {
        MaterialRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Material request not found"));
        if (!req.getRequesterId().equals(actorId) && !req.getOwnerId().equals(actorId) && actorRole != UserRole.ADMIN) {
            throw new ForbiddenException("You do not have access to this request");
        }
        return req;
    }

    public PagedResponse<MaterialRequest> getMyRequests(long requesterId, String status, int page, int pageSize) {
        List<MaterialRequest> items = requestRepository.findByRequester(requesterId, status, page, pageSize);
        long total = requestRepository.countByRequester(requesterId, status);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public PagedResponse<MaterialRequest> getIncomingRequests(long ownerId, String status, int page, int pageSize) {
        List<MaterialRequest> items = requestRepository.findIncomingForOwner(ownerId, status, page, pageSize);
        long total = requestRepository.countIncomingForOwner(ownerId, status);
        return new PagedResponse<>(items, page, pageSize, total);
    }

    public List<Transaction> getUserTransactions(long userId) {
        return transactionRepository.findByUser(userId);
    }

    private Instant parseOptionalInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid ISO-8601 date format for scheduledAt");
        }
    }
}
