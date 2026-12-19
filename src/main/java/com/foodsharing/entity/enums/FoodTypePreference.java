package com.foodsharing.entity.enums;

public enum FoodTypePreference {
    VEG("Vegetarian Only"),
    NON_VEG("Non-Vegetarian Only"),
    BOTH("Both Veg & Non-Veg");

    private final String displayName;

    FoodTypePreference(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isCompatibleWith(FoodType foodType) {
        if (this == BOTH) {
            return true;
        }
        return this.name().equals(foodType.name());
    }
}
