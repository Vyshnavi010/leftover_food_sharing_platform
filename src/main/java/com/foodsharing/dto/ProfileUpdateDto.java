package com.foodsharing.dto;

import com.foodsharing.entity.enums.AvailabilityStatus;
import com.foodsharing.entity.enums.DonorType;
import com.foodsharing.entity.enums.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ProfileUpdateDto {

    @NotBlank(message = "Full name is required")
    @Size(max = 120)
    private String fullName;

    @NotBlank(message = "Phone is required")
    @Size(max = 20)
    private String phone;

    @Size(max = 300)
    private String address;

    @Size(max = 80)
    private String city;

    private BigDecimal latitude;
    private BigDecimal longitude;

    // Donor
    private DonorType donorType;
    private String donorOrganizationName;
    private String landmark;
    private String defaultPickupNotes;

    // Volunteer
    private VehicleType vehicleType;
    private String vehicleNumber;
    private AvailabilityStatus availabilityStatus;
    private BigDecimal maxCapacityKg;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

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

    public String getDefaultPickupNotes() { return defaultPickupNotes; }
    public void setDefaultPickupNotes(String defaultPickupNotes) { this.defaultPickupNotes = defaultPickupNotes; }

    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public AvailabilityStatus getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public BigDecimal getMaxCapacityKg() { return maxCapacityKg; }
    public void setMaxCapacityKg(BigDecimal maxCapacityKg) { this.maxCapacityKg = maxCapacityKg; }
}
