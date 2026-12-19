package com.foodsharing.entity.enums;

public enum FoodCategory {
    COOKED_MEAL("Cooked Meal"),
    PACKAGED("Packaged Food"),
    BAKERY("Bakery Items"),
    FRUITS_VEGETABLES("Fruits & Vegetables"),
    DAIRY("Dairy Products"),
    GRAINS("Grains & Dry Rations"),
    BEVERAGES("Beverages");

    private final String displayName;

    FoodCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
