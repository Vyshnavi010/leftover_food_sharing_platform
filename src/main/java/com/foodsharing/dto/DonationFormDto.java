package com.foodsharing.dto;

import com.foodsharing.entity.enums.FoodCategory;
import com.foodsharing.entity.enums.FoodType;
import com.foodsharing.entity.enums.StorageCondition;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DonationFormDto {

    @NotBlank(message = "Food name is required")
    @Size(min = 3, max = 180, message = "Food name must be between 3 and 180 characters")
    private String foodName;

    @Size(max = 600, message = "Description cannot exceed 600 characters")
    private String description;

    @NotNull(message = "Please select a food category")
    private FoodCategory category;

    @NotNull(message = "Please specify Vegetarian or Non-Vegetarian")
    private FoodType foodType;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.5", message = "Minimum quantity is 0.5 kg")
    @DecimalMax(value = "2000.0", message = "Quantity cannot exceed 2000 kg per listing")
    private BigDecimal quantityKg;

    @NotNull(message = "Preparation time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime preparedAt;

    @NotNull(message = "Pickup deadline is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime pickupDeadline;

    @NotNull(message = "Storage condition is required")
    private StorageCondition storageCondition;

    @Size(max = 400)
    private String handlingInstructions;

    @NotBlank(message = "Allergen information is required (write 'None known' if allergen-free)")
    @Size(max = 300)
    private String allergenInfo;

    @AssertTrue(message = "You must confirm that food handling and preparation details are accurate")
    private boolean safetyDeclaredByDonor;

    @NotBlank(message = "Pickup address is required")
    @Size(max = 300)
    private String pickupAddress;

    @NotBlank(message = "City is required")
    @Size(max = 80)
    private String city;

    @NotNull(message = "Please pick a valid location latitude on the map")
    private BigDecimal latitude;

    @NotNull(message = "Please pick a valid location longitude on the map")
    private BigDecimal longitude;

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public FoodCategory getCategory() { return category; }
    public void setCategory(FoodCategory category) { this.category = category; }

    public FoodType getFoodType() { return foodType; }
    public void setFoodType(FoodType foodType) { this.foodType = foodType; }

    public BigDecimal getQuantityKg() { return quantityKg; }
    public void setQuantityKg(BigDecimal quantityKg) { this.quantityKg = quantityKg; }

    public LocalDateTime getPreparedAt() { return preparedAt; }
    public void setPreparedAt(LocalDateTime preparedAt) { this.preparedAt = preparedAt; }

    public LocalDateTime getPickupDeadline() { return pickupDeadline; }
    public void setPickupDeadline(LocalDateTime pickupDeadline) { this.pickupDeadline = pickupDeadline; }

    public StorageCondition getStorageCondition() { return storageCondition; }
    public void setStorageCondition(StorageCondition storageCondition) { this.storageCondition = storageCondition; }

    public String getHandlingInstructions() { return handlingInstructions; }
    public void setHandlingInstructions(String handlingInstructions) { this.handlingInstructions = handlingInstructions; }

    public String getAllergenInfo() { return allergenInfo; }
    public void setAllergenInfo(String allergenInfo) { this.allergenInfo = allergenInfo; }

    public boolean isSafetyDeclaredByDonor() { return safetyDeclaredByDonor; }
    public void setSafetyDeclaredByDonor(boolean safetyDeclaredByDonor) { this.safetyDeclaredByDonor = safetyDeclaredByDonor; }

    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
}
