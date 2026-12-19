package com.foodsharing.entity.enums;

public enum NotificationType {
    INFO("Info"),
    MATCH("Match"),
    STATUS("Status"),
    SAFETY("Safety"),
    VERIFICATION("Verification"),
    ASSIGNMENT("Assignment"),
    ALERT("Alert");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
