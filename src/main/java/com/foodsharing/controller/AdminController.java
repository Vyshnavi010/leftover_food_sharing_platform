package com.foodsharing.controller;

import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AnalyticsService analyticsService;
    private final UserService userService;
    private final DonationService donationService;
    private final AssignmentService assignmentService;
    private final FeedbackService feedbackService;

    public AdminController(AnalyticsService analyticsService,
                           UserService userService,
                           DonationService donationService,
                           AssignmentService assignmentService,
                           FeedbackService feedbackService) {
        this.analyticsService = analyticsService;
        this.userService = userService;
        this.donationService = donationService;
        this.assignmentService = assignmentService;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Map<String, Object> analytics = analyticsService.getAdminAnalytics();
        model.addAllAttributes(analytics);
        model.addAttribute("recentDonations", donationService.searchDonations(null, null, null, null, null).stream().limit(8).toList());
        model.addAttribute("pendingNgoList", userService.getAllNgos().stream()
                .filter(n -> n.getVerificationStatus() == VerificationStatus.PENDING).toList());
        return "admin/dashboard";
    }

    @GetMapping("/ngos")
    public String ngoVerification(Model model) {
        model.addAttribute("ngos", userService.getAllNgos());
        return "admin/ngos";
    }

    @PostMapping("/ngos/{id}/verify")
    public String verifyNgo(@PathVariable Long id,
                            @RequestParam VerificationStatus status,
                            @RequestParam(required = false) String notes,
                            @AuthenticationPrincipal CustomUserDetails principal,
                            RedirectAttributes redirectAttributes) {
        userService.verifyNgo(id, status, notes, principal.getUser());
        redirectAttributes.addFlashAttribute("successMessage",
                "NGO verification status updated to " + status.getDisplayName() + ".");
        return "redirect:/admin/ngos";
    }

    @GetMapping("/users")
    public String manageUsers(@RequestParam(required = false) Role role, Model model) {
        var users = userService.getAllUsers();
        if (role != null) {
            users = users.stream().filter(u -> u.getRole() == role).toList();
        }
        model.addAttribute("users", users);
        model.addAttribute("roles", Role.values());
        model.addAttribute("selectedRole", role);
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails principal,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.toggleUserActive(id, principal.getUser());
            redirectAttributes.addFlashAttribute("successMessage", "User account status updated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/donations")
    public String manageDonations(@RequestParam(required = false) DonationStatus status,
                                  @RequestParam(required = false) FoodCategory category,
                                  @RequestParam(required = false) FoodType foodType,
                                  @RequestParam(required = false) String city,
                                  @RequestParam(required = false) String q,
                                  Model model) {
        List<FoodDonation> donations = donationService.searchDonations(status, category, foodType, city, q);
        model.addAttribute("donations", donations);
        model.addAttribute("assignments", assignmentService.getAllAssignments());
        model.addAttribute("statuses", DonationStatus.values());
        model.addAttribute("categories", FoodCategory.values());
        model.addAttribute("foodTypes", FoodType.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedFoodType", foodType);
        model.addAttribute("selectedCity", city);
        model.addAttribute("query", q);
        return "admin/donations";
    }

    @PostMapping("/donations/{id}/cancel")
    public String cancelDonation(@PathVariable Long id,
                                 @RequestParam(required = false) String reason,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            donationService.cancelDonation(id, principal.getUser(), reason != null ? reason : "Cancelled by administrator");
            redirectAttributes.addFlashAttribute("successMessage", "Donation cancelled by administrator.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/donations";
    }

    @PostMapping("/donations/expire-check")
    public String triggerExpirationCheck(RedirectAttributes redirectAttributes) {
        int count = donationService.expireOverdueDonations();
        redirectAttributes.addFlashAttribute("successMessage",
                count > 0 ? "Expiration check completed: " + count + " overdue donation(s) marked Expired."
                        : "Expiration check completed: no overdue donations found.");
        return "redirect:/admin/donations";
    }

    @GetMapping("/analytics")
    public String analytics(Model model) {
        model.addAllAttributes(analyticsService.getAdminAnalytics());
        model.addAttribute("monthlyReport", analyticsService.getCurrentMonthReport());
        LocalDate now = LocalDate.now();
        model.addAttribute("currentYear", now.getYear());
        model.addAttribute("currentMonth", now.getMonthValue());
        return "admin/analytics";
    }

    @GetMapping("/reports/csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) Integer year,
                                            @RequestParam(required = false) Integer month) {
        String csv = analyticsService.generateDonationsCsv(year, month);
        String filename = (year != null && month != null)
                ? String.format("food_rescue_report_%d_%02d.csv", year, month)
                : "food_rescue_report_all.csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/complaints")
    public String complaints(Model model) {
        model.addAttribute("complaints", feedbackService.getAllComplaints());
        model.addAttribute("feedbacks", feedbackService.getAllFeedback());
        model.addAttribute("complaintStatuses", ComplaintStatus.values());
        return "admin/complaints";
    }

    @PostMapping("/complaints/{id}/resolve")
    public String resolveComplaint(@PathVariable Long id,
                                   @RequestParam ComplaintStatus status,
                                   @RequestParam(required = false) String adminResponse,
                                   @AuthenticationPrincipal CustomUserDetails principal,
                                   RedirectAttributes redirectAttributes) {
        feedbackService.resolveComplaint(id, status, adminResponse, principal.getUser());
        redirectAttributes.addFlashAttribute("successMessage", "Complaint updated to " + status.getDisplayName() + ".");
        return "redirect:/admin/complaints";
    }
}
