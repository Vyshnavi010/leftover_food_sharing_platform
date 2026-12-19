package com.foodsharing.entity.enums;

public enum AvailabilityStatus {
    AVAILABLE("Available"),
    BUSY("Busy"),
    OFFLINE("Offline");

    private final String displayName;

    AvailabilityStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
