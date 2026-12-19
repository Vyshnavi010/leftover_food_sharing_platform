package com.foodsharing.dto;

import com.foodsharing.entity.enums.DonorType;
import com.foodsharing.entity.enums.FoodTypePreference;
import com.foodsharing.entity.enums.Role;
import com.foodsharing.entity.enums.VehicleType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public class RegisterDto {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
    private String fullName;

    @NotBlank(message = "Email address is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 160)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Enter a valid phone number")
    private String phone;

    @NotNull(message = "Please select a role")
    private Role role = Role.DONOR;

    @NotBlank(message = "Address is required")
    @Size(max = 300)
    private String address;

    @NotBlank(message = "City is required")
    @Size(max = 80)
    private String city;

    private BigDecimal latitude;
    private BigDecimal longitude;

    // Donor-specific
    private DonorType donorType = DonorType.HOUSEHOLD;
    private String donorOrganizationName;
    private String landmark;

    // NGO-specific
    private String ngoOrganizationName;
    private String registrationNumber;
    private String contactPerson;
    private BigDecimal dailyCapacityKg = new BigDecimal("50.00");
    private FoodTypePreference preferredFoodTypes = FoodTypePreference.BOTH;
    private List<String> preferredCategories;
    private Integer beneficiariesCount = 50;
    private BigDecimal serviceRadiusKm = new BigDecimal("25.00");
    private String missionStatement;

    // Volunteer-specific
    private VehicleType vehicleType = VehicleType.MOTORBIKE;
    private String vehicleNumber;
    private String idProofType;
    private String idProofNumber;
    private BigDecimal maxCapacityKg = new BigDecimal("25.00");

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public DonorType getDonorType() { return donorType; }
    public void setDonorType(DonorType donorType) { this.donorType = donorType; }

    public String getDonorOrganizationName() { return donorOrganizationName; }
    public void setDonorOrganizationName(String donorOrganizationName) { this.donorOrganizationName = donorOrganizationName; }

    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }

    public String getNgoOrganizationName() { return ngoOrganizationName; }
    public void setNgoOrganizationName(String ngoOrganizationName) { this.ngoOrganizationName = ngoOrganizationName; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public BigDecimal getDailyCapacityKg() { return dailyCapacityKg; }
    public void setDailyCapacityKg(BigDecimal dailyCapacityKg) { this.dailyCapacityKg = dailyCapacityKg; }

    public FoodTypePreference getPreferredFoodTypes() { return preferredFoodTypes; }
    public void setPreferredFoodTypes(FoodTypePreference preferredFoodTypes) { this.preferredFoodTypes = preferredFoodTypes; }

    public List<String> getPreferredCategories() { return preferredCategories; }
    public void setPreferredCategories(List<String> preferredCategories) { this.preferredCategories = preferredCategories; }

    public Integer getBeneficiariesCount() { return beneficiariesCount; }
    public void setBeneficiariesCount(Integer beneficiariesCount) { this.beneficiariesCount = beneficiariesCount; }

    public BigDecimal getServiceRadiusKm() { return serviceRadiusKm; }
    public void setServiceRadiusKm(BigDecimal serviceRadiusKm) { this.serviceRadiusKm = serviceRadiusKm; }

    public String getMissionStatement() { return missionStatement; }
    public void setMissionStatement(String missionStatement) { this.missionStatement = missionStatement; }

    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getIdProofType() { return idProofType; }
    public void setIdProofType(String idProofType) { this.idProofType = idProofType; }

    public String getIdProofNumber() { return idProofNumber; }
    public void setIdProofNumber(String idProofNumber) { this.idProofNumber = idProofNumber; }

    public BigDecimal getMaxCapacityKg() { return maxCapacityKg; }
    public void setMaxCapacityKg(BigDecimal maxCapacityKg) { this.maxCapacityKg = maxCapacityKg; }
}
