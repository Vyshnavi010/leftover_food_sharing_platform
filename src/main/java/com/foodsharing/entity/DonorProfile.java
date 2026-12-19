package com.foodsharing.entity;

import com.foodsharing.entity.enums.DonorType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "donor_profiles")
public class DonorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "donor_type", nullable = false, length = 30)
    private DonorType donorType = DonorType.HOUSEHOLD;

    @Size(max = 160)
    @Column(name = "organization_name", length = 160)
    private String organizationName;

    @Size(max = 180)
    @Column(name = "landmark", length = 180)
    private String landmark;

    @Size(max = 400)
    @Column(name = "default_pickup_notes", length = 400)
    private String defaultPickupNotes;

    @Column(name = "total_donated_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalDonatedKg = BigDecimal.ZERO;

    @Column(name = "total_donations_count", nullable = false)
    private int totalDonationsCount = 0;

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

    public DonorType getDonorType() { return donorType; }
    public void setDonorType(DonorType donorType) { this.donorType = donorType; }

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }

    public String getDefaultPickupNotes() { return defaultPickupNotes; }
    public void setDefaultPickupNotes(String defaultPickupNotes) { this.defaultPickupNotes = defaultPickupNotes; }

    public BigDecimal getTotalDonatedKg() { return totalDonatedKg; }
    public void setTotalDonatedKg(BigDecimal totalDonatedKg) { this.totalDonatedKg = totalDonatedKg; }

    public int getTotalDonationsCount() { return totalDonationsCount; }
    public void setTotalDonationsCount(int totalDonationsCount) { this.totalDonationsCount = totalDonationsCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getDisplayName() {
        if (organizationName != null && !organizationName.isBlank()) {
            return organizationName;
        }
        return user != null ? user.getFullName() : "Donor";
    }
}
