package com.recycleconnect.enums;

public enum RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    READY_FOR_COLLECTION,
    COMPLETED,
    CANCELLED;

    public boolean canTransitionTo(RequestStatus target) {
        return switch (this) {
            case PENDING -> target == ACCEPTED || target == REJECTED || target == CANCELLED;
            case ACCEPTED -> target == READY_FOR_COLLECTION || target == CANCELLED;
            case READY_FOR_COLLECTION -> target == COMPLETED || target == CANCELLED;
            case REJECTED, COMPLETED, CANCELLED -> false;
        };
    }
}
