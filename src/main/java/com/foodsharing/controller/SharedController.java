package com.foodsharing.controller;

import com.foodsharing.dto.ComplaintFormDto;
import com.foodsharing.dto.FeedbackFormDto;
import com.foodsharing.dto.ProfileUpdateDto;
import com.foodsharing.entity.*;
import com.foodsharing.entity.enums.*;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.*;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class SharedController {

    private final DonationService donationService;
    private final MatchingService matchingService;
    private final AssignmentService assignmentService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final FeedbackService feedbackService;

    public SharedController(DonationService donationService,
                            MatchingService matchingService,
                            AssignmentService assignmentService,
                            UserService userService,
                            NotificationService notificationService,
                            FeedbackService feedbackService) {
        this.donationService = donationService;
        this.matchingService = matchingService;
        this.assignmentService = assignmentService;
        this.userService = userService;
        this.notificationService = notificationService;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/donations/{id}/track")
    public String trackDonation(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails principal,
                                Model model) {
        User currentUser = userService.getUserById(principal.getUserId());
        FoodDonation donation = donationService.getById(id);

        if (!donationService.canUserViewDonation(currentUser, donation)) {
            throw new AccessDeniedException("You are not authorized to view this donation.");
        }

        List<DonationStatusHistory> history = donationService.getHistory(donation);
        List<DonationMatch> matches = matchingService.getMatchesForDonation(donation);
        Optional<PickupAssignment> assignmentOpt = assignmentService.getByDonation(donation);

        model.addAttribute("donation", donation);
        model.addAttribute("history", history);
        model.addAttribute("matches", matches);
        model.addAttribute("assignment", assignmentOpt.orElse(null));
        model.addAttribute("timelineSteps", List.of(
                DonationStatus.POSTED,
                DonationStatus.UNDER_VALIDATION,
                DonationStatus.MATCHED,
                DonationStatus.ACCEPTED,
                DonationStatus.VOLUNTEER_ASSIGNED,
                DonationStatus.PICKED_UP,
                DonationStatus.IN_TRANSIT,
                DonationStatus.DELIVERED,
                DonationStatus.COMPLETED
        ));
        if (currentUser.getRole() == Role.NGO) {
            model.addAttribute("ngoProfile", userService.getNgoProfile(currentUser));
            model.addAttribute("availableVolunteers", userService.getAvailableVolunteers());
        }
        return "tracking";
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        ProfileUpdateDto dto = new ProfileUpdateDto();
        dto.setFullName(user.getFullName());
        dto.setPhone(user.getPhone());
        dto.setAddress(user.getAddress());
        dto.setCity(user.getCity());
        dto.setLatitude(user.getLatitude());
        dto.setLongitude(user.getLongitude());

        if (user.getRole() == Role.DONOR) {
            DonorProfile dp = userService.getDonorProfile(user);
            dto.setDonorType(dp.getDonorType());
            dto.setDonorOrganizationName(dp.getOrganizationName());
            dto.setLandmark(dp.getLandmark());
            dto.setDefaultPickupNotes(dp.getDefaultPickupNotes());
            model.addAttribute("donorProfile", dp);
            model.addAttribute("donorTypes", DonorType.values());
        } else if (user.getRole() == Role.NGO) {
            model.addAttribute("ngoProfile", userService.getNgoProfile(user));
        } else if (user.getRole() == Role.VOLUNTEER) {
            VolunteerProfile vp = userService.getVolunteerProfile(user);
            dto.setVehicleType(vp.getVehicleType());
            dto.setVehicleNumber(vp.getVehicleNumber());
            dto.setAvailabilityStatus(vp.getAvailabilityStatus());
            dto.setMaxCapacityKg(vp.getMaxCapacityKg());
            model.addAttribute("volunteerProfile", vp);
            model.addAttribute("vehicleTypes", VehicleType.values());
            model.addAttribute("availabilityStatuses", AvailabilityStatus.values());
        }

        model.addAttribute("profileDto", dto);
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileDto") ProfileUpdateDto dto,
                                BindingResult result,
                                @AuthenticationPrincipal CustomUserDetails principal,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all required profile fields accurately.");
            return "redirect:/profile";
        }
        userService.updateProfile(principal.getUser(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
        return "redirect:/profile";
    }

    @GetMapping("/notifications")
    public String notificationsPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        model.addAttribute("notifications", notificationService.getUserNotifications(user));
        return "notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id,
                           @AuthenticationPrincipal CustomUserDetails principal) {
        notificationService.markAsRead(id, principal.getUser());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead(@AuthenticationPrincipal CustomUserDetails principal,
                              RedirectAttributes redirectAttributes) {
        notificationService.markAllAsRead(principal.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "All notifications marked as read.");
        return "redirect:/notifications";
    }

    @GetMapping("/feedback")
    public String feedbackPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        model.addAttribute("feedbackForm", new FeedbackFormDto());
        model.addAttribute("complaintForm", new ComplaintFormDto());
        model.addAttribute("complaintCategories", ComplaintCategory.values());
        model.addAttribute("myFeedback", feedbackService.getFeedbackByUser(user));
        model.addAttribute("myComplaints", feedbackService.getComplaintsByUser(user));

        List<FoodDonation> userDonations = switch (user.getRole()) {
            case DONOR -> donationService.getDonationsByDonor(userService.getDonorProfile(user));
            case NGO -> donationService.getDonationsByNgo(userService.getNgoProfile(user));
            case ADMIN -> donationService.searchDonations(null, null, null, null, null);
            case VOLUNTEER -> assignmentService.getAssignmentsForVolunteer(userService.getVolunteerProfile(user))
                    .stream().map(PickupAssignment::getDonation).toList();
        };
        model.addAttribute("userDonations", userDonations);
        return "feedback";
    }

    @PostMapping("/feedback/submit")
    public String submitFeedback(@Valid @ModelAttribute("feedbackForm") FeedbackFormDto dto,
                                 BindingResult result,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please provide a valid rating, subject, and comment.");
            return "redirect:/feedback";
        }
        feedbackService.submitFeedback(principal.getUser(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "Thank you for sharing your feedback!");
        return "redirect:/feedback";
    }

    @PostMapping("/complaints/submit")
    public String submitComplaint(@Valid @ModelAttribute("complaintForm") ComplaintFormDto dto,
                                  BindingResult result,
                                  @AuthenticationPrincipal CustomUserDetails principal,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill in all complaint details.");
            return "redirect:/feedback";
        }
        feedbackService.submitComplaint(principal.getUser(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "Your complaint has been submitted to the administrator for review.");
        return "redirect:/feedback";
    }
}
