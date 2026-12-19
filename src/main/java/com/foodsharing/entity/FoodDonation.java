package com.foodsharing.entity;

import com.foodsharing.entity.enums.DonationStatus;
import com.foodsharing.entity.enums.FoodCategory;
import com.foodsharing.entity.enums.FoodType;
import com.foodsharing.entity.enums.StorageCondition;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_donations", indexes = {
        @Index(name = "idx_donation_status", columnList = "status"),
        @Index(name = "idx_donation_deadline", columnList = "pickup_deadline"),
        @Index(name = "idx_donation_city", columnList = "city"),
        @Index(name = "idx_donation_category", columnList = "category"),
        @Index(name = "idx_donation_donor", columnList = "donor_id"),
        @Index(name = "idx_donation_ngo", columnList = "accepted_ngo_id"),
        @Index(name = "idx_donation_created", columnList = "created_at")
})
public class FoodDonation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private DonorProfile donor;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "accepted_ngo_id")
    private NgoProfile acceptedNgo;

    @NotBlank
    @Size(max = 180)
    @Column(name = "food_name", nullable = false, length = 180)
    private String foodName;

    @Size(max = 600)
    @Column(name = "description", length = 600)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private FoodCategory category;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "food_type", nullable = false, length = 15)
    private FoodType foodType;

    @NotNull
    @DecimalMin("0.5")
    @Column(name = "quantity_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal quantityKg;

    @Column(name = "estimated_meals", nullable = false)
    private int estimatedMeals;

    @Column(name = "image_path", length = 255)
    private String imagePath;

    @NotNull
    @Column(name = "prepared_at", nullable = false)
    private LocalDateTime preparedAt;

    @NotNull
    @Column(name = "pickup_deadline", nullable = false)
    private LocalDateTime pickupDeadline;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "storage_condition", nullable = false, length = 30)
    private StorageCondition storageCondition;

    @Size(max = 400)
    @Column(name = "handling_instructions", length = 400)
    private String handlingInstructions;

    @Size(max = 300)
    @Column(name = "allergen_info", length = 300)
    private String allergenInfo;

    @Column(name = "safety_declared_by_donor", nullable = false)
    private boolean safetyDeclaredByDonor = false;

    @NotBlank
    @Size(max = 300)
    @Column(name = "pickup_address", nullable = false, length = 300)
    private String pickupAddress;

    @NotBlank
    @Size(max = 80)
    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @NotNull
    @Column(name = "latitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @NotNull
    @Column(name = "longitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private DonationStatus status = DonationStatus.POSTED;

    @Size(max = 400)
    @Column(name = "rejection_reason", length = 400)
    private String rejectionReason;

    @Size(max = 400)
    @Column(name = "cancellation_reason", length = 400)
    private String cancellationReason;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isPastDeadline() {
        return pickupDeadline != null && pickupDeadline.isBefore(LocalDateTime.now());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DonorProfile getDonor() { return donor; }
    public void setDonor(DonorProfile donor) { this.donor = donor; }

    public NgoProfile getAcceptedNgo() { return acceptedNgo; }
    public void setAcceptedNgo(NgoProfile acceptedNgo) { this.acceptedNgo = acceptedNgo; }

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

    public int getEstimatedMeals() { return estimatedMeals; }
    public void setEstimatedMeals(int estimatedMeals) { this.estimatedMeals = estimatedMeals; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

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

    public DonationStatus getStatus() { return status; }
    public void setStatus(DonationStatus status) { this.status = status; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
