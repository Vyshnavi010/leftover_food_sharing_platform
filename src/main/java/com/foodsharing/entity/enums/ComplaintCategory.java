package com.foodsharing.entity.enums;

public enum ComplaintCategory {
    FOOD_SAFETY("Food Safety Concern"),
    DELAYED_PICKUP("Delayed Pickup"),
    NO_SHOW("No-Show"),
    BEHAVIOR("Misconduct / Behavior"),
    QUALITY("Food Quality"),
    TECHNICAL("Technical Issue"),
    OTHER("Other");

    private final String displayName;

    ComplaintCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
