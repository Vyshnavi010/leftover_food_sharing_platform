package com.foodsharing.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class FeedbackFormDto {

    private Long donationId;

    @Min(value = 1, message = "Rating must be between 1 and 5")
    @Max(value = 5, message = "Rating must be between 1 and 5")
    private int rating = 5;

    @NotBlank(message = "Subject is required")
    @Size(max = 160)
    private String subject;

    @NotBlank(message = "Comments are required")
    @Size(max = 1000)
    private String comments;

    public Long getDonationId() { return donationId; }
    public void setDonationId(Long donationId) { this.donationId = donationId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
}
