package com.foodsharing.entity;

import com.foodsharing.entity.enums.FoodCategory;
import com.foodsharing.entity.enums.FoodTypePreference;
import com.foodsharing.entity.enums.VerificationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "ngo_profiles", indexes = {
        @Index(name = "idx_ngo_verification", columnList = "verification_status"),
        @Index(name = "idx_ngo_accepting", columnList = "accepting_donations")
})
public class NgoProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @NotBlank
    @Size(max = 180)
    @Column(name = "organization_name", nullable = false, length = 180)
    private String organizationName;

    @NotBlank
    @Size(max = 80)
    @Column(name = "registration_number", nullable = false, unique = true, length = 80)
    private String registrationNumber;

    @NotBlank
    @Size(max = 120)
    @Column(name = "contact_person", nullable = false, length = 120)
    private String contactPerson;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Size(max = 400)
    @Column(name = "verification_notes", length = 400)
    private String verificationNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by")
    private User verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @NotNull
    @DecimalMin("1.0")
    @Column(name = "daily_capacity_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyCapacityKg = new BigDecimal("50.00");

    @NotNull
    @DecimalMin("0.0")
    @Column(name = "current_available_capacity_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal currentAvailableCapacityKg = new BigDecimal("50.00");

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_food_types", nullable = false, length = 20)
    private FoodTypePreference preferredFoodTypes = FoodTypePreference.BOTH;

    @Column(name = "preferred_categories", nullable = false, length = 300)
    private String preferredCategories = "COOKED_MEAL,PACKAGED,BAKERY,FRUITS_VEGETABLES,DAIRY,GRAINS,BEVERAGES";

    @Column(name = "operating_hours_start", nullable = false, length = 10)
    private String operatingHoursStart = "06:00";

    @Column(name = "operating_hours_end", nullable = false, length = 10)
    private String operatingHoursEnd = "22:00";

    @Column(name = "accepting_donations", nullable = false)
    private boolean acceptingDonations = true;

    @Column(name = "service_radius_km", nullable = false, precision = 6, scale = 2)
    private BigDecimal serviceRadiusKm = new BigDecimal("25.00");

    @Column(name = "beneficiaries_count", nullable = false)
    private int beneficiariesCount = 50;

    @Column(name = "total_received_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalReceivedKg = BigDecimal.ZERO;

    @Size(max = 500)
    @Column(name = "mission_statement", length = 500)
    private String missionStatement;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public boolean prefersCategory(FoodCategory category) {
        if (preferredCategories == null || preferredCategories.isBlank() || category == null) {
            return false;
        }
        Set<String> set = Arrays.stream(preferredCategories.split(","))
                .map(String::trim)
                .collect(Collectors.toSet());
        return set.contains(category.name());
    }

    public Set<String> getPreferredCategorySet() {
        if (preferredCategories == null || preferredCategories.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(preferredCategories.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }

    public String getVerificationNotes() { return verificationNotes; }
    public void setVerificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; }

    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public BigDecimal getDailyCapacityKg() { return dailyCapacityKg; }
    public void setDailyCapacityKg(BigDecimal dailyCapacityKg) { this.dailyCapacityKg = dailyCapacityKg; }

    public BigDecimal getCurrentAvailableCapacityKg() { return currentAvailableCapacityKg; }
    public void setCurrentAvailableCapacityKg(BigDecimal currentAvailableCapacityKg) { this.currentAvailableCapacityKg = currentAvailableCapacityKg; }

    public FoodTypePreference getPreferredFoodTypes() { return preferredFoodTypes; }
    public void setPreferredFoodTypes(FoodTypePreference preferredFoodTypes) { this.preferredFoodTypes = preferredFoodTypes; }

    public String getPreferredCategories() { return preferredCategories; }
    public void setPreferredCategories(String preferredCategories) { this.preferredCategories = preferredCategories; }

    public String getOperatingHoursStart() { return operatingHoursStart; }
    public void setOperatingHoursStart(String operatingHoursStart) { this.operatingHoursStart = operatingHoursStart; }

    public String getOperatingHoursEnd() { return operatingHoursEnd; }
    public void setOperatingHoursEnd(String operatingHoursEnd) { this.operatingHoursEnd = operatingHoursEnd; }

    public boolean isAcceptingDonations() { return acceptingDonations; }
    public void setAcceptingDonations(boolean acceptingDonations) { this.acceptingDonations = acceptingDonations; }

    public BigDecimal getServiceRadiusKm() { return serviceRadiusKm; }
    public void setServiceRadiusKm(BigDecimal serviceRadiusKm) { this.serviceRadiusKm = serviceRadiusKm; }

    public int getBeneficiariesCount() { return beneficiariesCount; }
    public void setBeneficiariesCount(int beneficiariesCount) { this.beneficiariesCount = beneficiariesCount; }

    public BigDecimal getTotalReceivedKg() { return totalReceivedKg; }
    public void setTotalReceivedKg(BigDecimal totalReceivedKg) { this.totalReceivedKg = totalReceivedKg; }

    public String getMissionStatement() { return missionStatement; }
    public void setMissionStatement(String missionStatement) { this.missionStatement = missionStatement; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
