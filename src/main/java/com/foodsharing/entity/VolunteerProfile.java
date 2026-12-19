package com.foodsharing.entity;

import com.foodsharing.entity.enums.AvailabilityStatus;
import com.foodsharing.entity.enums.VehicleType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "volunteer_profiles", indexes = {
        @Index(name = "idx_volunteer_availability", columnList = "availability_status")
})
public class VolunteerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType = VehicleType.MOTORBIKE;

    @Size(max = 40)
    @Column(name = "vehicle_number", length = 40)
    private String vehicleNumber;

    @Size(max = 40)
    @Column(name = "id_proof_type", length = 40)
    private String idProofType;

    @Size(max = 60)
    @Column(name = "id_proof_number", length = 60)
    private String idProofNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "availability_status", nullable = false, length = 20)
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.AVAILABLE;

    @Column(name = "max_capacity_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal maxCapacityKg = new BigDecimal("25.00");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_ngo_id")
    private NgoProfile assignedNgo;

    @Column(name = "completed_pickups_count", nullable = false)
    private int completedPickupsCount = 0;

    @Column(name = "total_rescued_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalRescuedKg = BigDecimal.ZERO;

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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public VehicleType getVehicleType() { return vehicleType; }
    public void setVehicleType(VehicleType vehicleType) { this.vehicleType = vehicleType; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getIdProofType() { return idProofType; }
    public void setIdProofType(String idProofType) { this.idProofType = idProofType; }

    public String getIdProofNumber() { return idProofNumber; }
    public void setIdProofNumber(String idProofNumber) { this.idProofNumber = idProofNumber; }

    public AvailabilityStatus getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) { this.availabilityStatus = availabilityStatus; }

    public BigDecimal getMaxCapacityKg() { return maxCapacityKg; }
    public void setMaxCapacityKg(BigDecimal maxCapacityKg) { this.maxCapacityKg = maxCapacityKg; }

    public NgoProfile getAssignedNgo() { return assignedNgo; }
    public void setAssignedNgo(NgoProfile assignedNgo) { this.assignedNgo = assignedNgo; }

    public int getCompletedPickupsCount() { return completedPickupsCount; }
    public void setCompletedPickupsCount(int completedPickupsCount) { this.completedPickupsCount = completedPickupsCount; }

    public BigDecimal getTotalRescuedKg() { return totalRescuedKg; }
    public void setTotalRescuedKg(BigDecimal totalRescuedKg) { this.totalRescuedKg = totalRescuedKg; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
