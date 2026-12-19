package com.foodsharing.entity.enums;

public enum AssignmentStatus {
    ASSIGNED("Assigned"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    PICKED_UP("Picked Up"),
    IN_TRANSIT("In Transit"),
    DELIVERED("Delivered"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String displayName;

    AssignmentStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
