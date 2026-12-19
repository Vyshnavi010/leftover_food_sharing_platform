package com.foodsharing.entity.enums;

public enum MatchStatus {
    RECOMMENDED("Recommended"),
    NOTIFIED("Notified"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled");

    private final String displayName;

    MatchStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
