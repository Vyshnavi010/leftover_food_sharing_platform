package com.foodsharing.entity.enums;

public enum DonorType {
    RESTAURANT("Restaurant"),
    HOTEL("Hotel"),
    HOSTEL("Hostel"),
    EVENT_ORGANIZER("Event Organizer"),
    HOUSEHOLD("Household"),
    CATERING("Catering Service"),
    OTHER("Other");

    private final String displayName;

    DonorType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
