package com.foodsharing.entity.enums;

public enum VehicleType {
    ON_FOOT("On Foot"),
    BICYCLE("Bicycle"),
    MOTORBIKE("Motorbike"),
    CAR("Car"),
    VAN("Van");

    private final String displayName;

    VehicleType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
