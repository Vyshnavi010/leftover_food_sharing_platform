package com.foodsharing.entity.enums;

public enum FoodType {
    VEG("Vegetarian"),
    NON_VEG("Non-Vegetarian");

    private final String displayName;

    FoodType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
