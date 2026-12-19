package com.foodsharing.controller;

import com.foodsharing.entity.PickupAssignment;
import com.foodsharing.entity.User;
import com.foodsharing.entity.VolunteerProfile;
import com.foodsharing.entity.enums.AssignmentStatus;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.AssignmentService;
import com.foodsharing.service.UserService;
import com.foodsharing.util.ImpactCalculatorUtil;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/volunteer")
public class VolunteerController {

    private final UserService userService;
    private final AssignmentService assignmentService;
    private final ImpactCalculatorUtil impactCalculator;

    public VolunteerController(UserService userService,
                               AssignmentService assignmentService,
                               ImpactCalculatorUtil impactCalculator) {
        this.userService = userService;
        this.assignmentService = assignmentService;
        this.impactCalculator = impactCalculator;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        VolunteerProfile volunteer = userService.getVolunteerProfile(user);
        List<PickupAssignment> assignments = assignmentService.getAssignmentsForVolunteer(volunteer);

        List<PickupAssignment> activeAssignments = assignments.stream()
                .filter(a -> a.getAssignmentStatus() == AssignmentStatus.ASSIGNED
                        || a.getAssignmentStatus() == AssignmentStatus.ACCEPTED
                        || a.getAssignmentStatus() == AssignmentStatus.PICKED_UP
                        || a.getAssignmentStatus() == AssignmentStatus.IN_TRANSIT)
                .toList();

        long completedCount = assignments.stream()
                .filter(a -> a.getAssignmentStatus() == AssignmentStatus.COMPLETED || a.getAssignmentStatus() == AssignmentStatus.DELIVERED)
                .count();

        model.addAttribute("volunteer", volunteer);
        model.addAttribute("activeAssignments", activeAssignments);
        model.addAttribute("recentCompleted", assignments.stream()
                .filter(a -> a.getAssignmentStatus() == AssignmentStatus.COMPLETED || a.getAssignmentStatus() == AssignmentStatus.DELIVERED)
                .limit(5).toList());
        model.addAttribute("activeCount", activeAssignments.size());
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("estimatedMeals", impactCalculator.estimateMeals(volunteer.getTotalRescuedKg()));
        return "volunteer/dashboard";
    }

    @GetMapping("/assignments")
    public String assignments(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        VolunteerProfile volunteer = userService.getVolunteerProfile(user);
        List<PickupAssignment> all = assignmentService.getAssignmentsForVolunteer(volunteer);

        model.addAttribute("volunteer", volunteer);
        model.addAttribute("assignments", all);
        return "volunteer/assignments";
    }

    @PostMapping("/assignments/{id}/respond")
    public String respond(@PathVariable Long id,
                          @RequestParam boolean accept,
                          @RequestParam(required = false) String reason,
                          @AuthenticationPrincipal CustomUserDetails principal,
                          RedirectAttributes redirectAttributes) {
        try {
            assignmentService.volunteerRespond(id, principal.getUser(), accept, reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    accept ? "Pickup assignment accepted! Please proceed to donor location and inspect food before collection."
                            : "Assignment declined. The NGO has been notified to reassign.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/volunteer/assignments";
    }

    @PostMapping("/assignments/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam AssignmentStatus status,
                               @RequestParam(required = false) String notes,
                               @AuthenticationPrincipal CustomUserDetails principal,
                               RedirectAttributes redirectAttributes) {
        try {
            assignmentService.updatePickupStatus(id, principal.getUser(), status, notes);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Pickup status updated to " + status.getDisplayName() + ".");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/volunteer/assignments";
    }
}
