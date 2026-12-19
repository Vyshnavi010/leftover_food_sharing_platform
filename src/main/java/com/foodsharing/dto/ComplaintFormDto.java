package com.foodsharing.dto;

import com.foodsharing.entity.enums.ComplaintCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ComplaintFormDto {

    private Long donationId;
    private Long againstUserId;

    @NotNull(message = "Please select a complaint category")
    private ComplaintCategory category;

    @NotBlank(message = "Subject is required")
    @Size(max = 160)
    private String subject;

    @NotBlank(message = "Please describe the issue")
    @Size(max = 1000)
    private String description;

    public Long getDonationId() { return donationId; }
    public void setDonationId(Long donationId) { this.donationId = donationId; }

    public Long getAgainstUserId() { return againstUserId; }
    public void setAgainstUserId(Long againstUserId) { this.againstUserId = againstUserId; }

    public ComplaintCategory getCategory() { return category; }
    public void setCategory(ComplaintCategory category) { this.category = category; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
