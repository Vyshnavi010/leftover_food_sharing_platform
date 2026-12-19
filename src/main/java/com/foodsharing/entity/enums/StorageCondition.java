package com.foodsharing.entity.enums;

public enum StorageCondition {
    HOT("Keep Hot (above 60°C)"),
    REFRIGERATED("Refrigerated (0–5°C)"),
    ROOM_TEMPERATURE("Room Temperature (sealed)"),
    FROZEN("Frozen (below -18°C)");

    private final String displayName;

    StorageCondition(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
