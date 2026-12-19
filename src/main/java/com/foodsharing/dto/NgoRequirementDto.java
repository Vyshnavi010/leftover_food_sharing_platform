package com.foodsharing.dto;

import com.foodsharing.entity.enums.FoodTypePreference;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class NgoRequirementDto {

    @NotBlank(message = "Organization name is required")
    @Size(max = 180)
    private String organizationName;

    @NotBlank(message = "Contact person is required")
    @Size(max = 120)
    private String contactPerson;

    @NotNull
    @DecimalMin(value = "1.0", message = "Daily capacity must be at least 1 kg")
    private BigDecimal dailyCapacityKg;

    @NotNull
    @DecimalMin(value = "0.0", message = "Available capacity cannot be negative")
    private BigDecimal currentAvailableCapacityKg;

    @NotNull
    private FoodTypePreference preferredFoodTypes;

    private List<String> preferredCategories;

    @NotBlank
    private String operatingHoursStart;

    @NotBlank
    private String operatingHoursEnd;

    private boolean acceptingDonations;

    @NotNull
    @DecimalMin(value = "1.0", message = "Service radius must be at least 1 km")
    private BigDecimal serviceRadiusKm;

    @Min(value = 1, message = "Beneficiaries count must be at least 1")
    private int beneficiariesCount;

    @Size(max = 500)
    private String missionStatement;

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public BigDecimal getDailyCapacityKg() { return dailyCapacityKg; }
    public void setDailyCapacityKg(BigDecimal dailyCapacityKg) { this.dailyCapacityKg = dailyCapacityKg; }

    public BigDecimal getCurrentAvailableCapacityKg() { return currentAvailableCapacityKg; }
    public void setCurrentAvailableCapacityKg(BigDecimal currentAvailableCapacityKg) { this.currentAvailableCapacityKg = currentAvailableCapacityKg; }

    public FoodTypePreference getPreferredFoodTypes() { return preferredFoodTypes; }
    public void setPreferredFoodTypes(FoodTypePreference preferredFoodTypes) { this.preferredFoodTypes = preferredFoodTypes; }

    public List<String> getPreferredCategories() { return preferredCategories; }
    public void setPreferredCategories(List<String> preferredCategories) { this.preferredCategories = preferredCategories; }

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

    public String getMissionStatement() { return missionStatement; }
    public void setMissionStatement(String missionStatement) { this.missionStatement = missionStatement; }
}
