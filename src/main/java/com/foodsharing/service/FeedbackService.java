package com.foodsharing.service;

import com.foodsharing.dto.ComplaintFormDto;
import com.foodsharing.dto.FeedbackFormDto;
import com.foodsharing.entity.Complaint;
import com.foodsharing.entity.Feedback;
import com.foodsharing.entity.User;
import com.foodsharing.entity.enums.ComplaintStatus;
import com.foodsharing.entity.enums.NotificationType;
import com.foodsharing.exception.ResourceNotFoundException;
import com.foodsharing.repository.ComplaintRepository;
import com.foodsharing.repository.FeedbackRepository;
import com.foodsharing.repository.FoodDonationRepository;
import com.foodsharing.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ComplaintRepository complaintRepository;
    private final FoodDonationRepository donationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FeedbackService(FeedbackRepository feedbackRepository,
                           ComplaintRepository complaintRepository,
                           FoodDonationRepository donationRepository,
                           UserRepository userRepository,
                           NotificationService notificationService) {
        this.feedbackRepository = feedbackRepository;
        this.complaintRepository = complaintRepository;
        this.donationRepository = donationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public Feedback submitFeedback(User user, FeedbackFormDto dto) {
        Feedback fb = new Feedback();
        fb.setUser(user);
        if (dto.getDonationId() != null) {
            donationRepository.findById(dto.getDonationId()).ifPresent(fb::setDonation);
        }
        fb.setRating(dto.getRating());
        fb.setSubject(dto.getSubject().trim());
        fb.setComments(dto.getComments().trim());
        return feedbackRepository.save(fb);
    }

    @Transactional
    public Complaint submitComplaint(User user, ComplaintFormDto dto) {
        Complaint c = new Complaint();
        c.setUser(user);
        if (dto.getDonationId() != null) {
            donationRepository.findById(dto.getDonationId()).ifPresent(c::setDonation);
        }
        if (dto.getAgainstUserId() != null) {
            userRepository.findById(dto.getAgainstUserId()).ifPresent(c::setAgainstUser);
        }
        c.setCategory(dto.getCategory());
        c.setSubject(dto.getSubject().trim());
        c.setDescription(dto.getDescription().trim());
        c.setStatus(ComplaintStatus.OPEN);
        c = complaintRepository.save(c);

        notificationService.notifyAdmins(
                "New Complaint: " + c.getCategory().getDisplayName(),
                user.getFullName() + " filed a complaint: " + c.getSubject(),
                NotificationType.ALERT,
                "COMPLAINT",
                c.getId(),
                "/admin/complaints"
        );
        return c;
    }

    @Transactional
    public void resolveComplaint(Long complaintId, ComplaintStatus status, String adminResponse, User admin) {
        Complaint c = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        c.setStatus(status);
        c.setAdminResponse(adminResponse != null ? adminResponse.trim() : null);
        c.setResolvedBy(admin);
        if (status == ComplaintStatus.RESOLVED || status == ComplaintStatus.DISMISSED) {
            c.setResolvedAt(LocalDateTime.now());
        }
        complaintRepository.save(c);

        notificationService.notifyUser(
                c.getUser(),
                "Complaint Update: " + status.getDisplayName(),
                "Your complaint '" + c.getSubject() + "' has been updated to " + status.getDisplayName()
                        + (adminResponse != null && !adminResponse.isBlank() ? ". Response: " + adminResponse : "."),
                NotificationType.INFO,
                "COMPLAINT",
                c.getId(),
                "/feedback"
        );
    }

    @Transactional(readOnly = true)
    public List<Feedback> getAllFeedback() {
        return feedbackRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Feedback> getFeedbackByUser(User user) {
        return feedbackRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getAllComplaints() {
        return complaintRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Complaint> getComplaintsByUser(User user) {
        return complaintRepository.findByUserOrderByCreatedAtDesc(user);
    }
}
