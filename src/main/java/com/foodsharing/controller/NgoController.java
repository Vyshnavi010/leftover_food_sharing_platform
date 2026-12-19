package com.foodsharing.controller;

import com.foodsharing.dto.NgoRequirementDto;
import com.foodsharing.entity.*;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.AssignmentService;
import com.foodsharing.service.DonationService;
import com.foodsharing.service.MatchingService;
import com.foodsharing.service.UserService;
import com.foodsharing.util.ImpactCalculatorUtil;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/ngo")
public class NgoController {

    private final UserService userService;
    private final DonationService donationService;
    private final MatchingService matchingService;
    private final AssignmentService assignmentService;
    private final ImpactCalculatorUtil impactCalculator;

    public NgoController(UserService userService,
                         DonationService donationService,
                         MatchingService matchingService,
                         AssignmentService assignmentService,
                         ImpactCalculatorUtil impactCalculator) {
        this.userService = userService;
        this.donationService = donationService;
        this.matchingService = matchingService;
        this.assignmentService = assignmentService;
        this.impactCalculator = impactCalculator;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        NgoProfile ngo = userService.getNgoProfile(user);
        List<DonationMatch> activeMatches = matchingService.getActiveMatchesForNgo(ngo);
        List<FoodDonation> acceptedDonations = donationService.getDonationsByNgo(ngo);
        List<PickupAssignment> assignments = assignmentService.getAssignmentsForNgo(ngo);
        List<VolunteerProfile> availableVolunteers = userService.getAvailableVolunteers();

        long activePickups = acceptedDonations.stream()
                .filter(d -> d.getStatus() == DonationStatus.ACCEPTED
                        || d.getStatus() == DonationStatus.VOLUNTEER_ASSIGNED
                        || d.getStatus() == DonationStatus.PICKED_UP
                        || d.getStatus() == DonationStatus.IN_TRANSIT
                        || d.getStatus() == DonationStatus.DELIVERED)
                .count();
        long completedCount = acceptedDonations.stream()
                .filter(d -> d.getStatus() == DonationStatus.COMPLETED)
                .count();

        BigDecimal receivedKg = ngo.getTotalReceivedKg() != null ? ngo.getTotalReceivedKg() : BigDecimal.ZERO;

        model.addAttribute("ngo", ngo);
        model.addAttribute("activeMatches", activeMatches.stream().limit(6).toList());
        model.addAttribute("acceptedDonations", acceptedDonations);
        model.addAttribute("assignments", assignments);
        model.addAttribute("availableVolunteers", availableVolunteers);
        model.addAttribute("pendingMatchCount", activeMatches.size());
        model.addAttribute("activePickups", activePickups);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("receivedKg", receivedKg);
        model.addAttribute("estimatedMeals", impactCalculator.estimateMeals(receivedKg));
        return "ngo/dashboard";
    }

    @GetMapping("/available")
    public String availableDonations(@RequestParam(required = false) String category,
                                     @RequestParam(required = false) String foodType,
                                     @RequestParam(required = false) String city,
                                     @RequestParam(required = false) String q,
                                     @AuthenticationPrincipal CustomUserDetails principal,
                                     Model model) {
        User user = userService.getUserById(principal.getUserId());
        NgoProfile ngo = userService.getNgoProfile(user);
        List<FoodDonation> donations = donationService.getAvailableDonationsForNgo(ngo, category, foodType, city, q);

        model.addAttribute("ngo", ngo);
        model.addAttribute("donations", donations);
        model.addAttribute("categories", FoodCategory.values());
        model.addAttribute("foodTypes", FoodType.values());
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedFoodType", foodType);
        model.addAttribute("selectedCity", city);
        model.addAttribute("query", q);
        return "ngo/available";
    }

    @GetMapping("/matches")
    public String matchedDonations(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        NgoProfile ngo = userService.getNgoProfile(user);
        List<DonationMatch> activeMatches = matchingService.getActiveMatchesForNgo(ngo);
        List<DonationMatch> allMatches = matchingService.getAllMatchesForNgo(ngo);

        model.addAttribute("ngo", ngo);
        model.addAttribute("activeMatches", activeMatches);
        model.addAttribute("pastMatches", allMatches.stream()
                .filter(m -> m.getMatchStatus() != MatchStatus.NOTIFIED && m.getMatchStatus() != MatchStatus.RECOMMENDED)
                .toList());
        return "ngo/matches";
    }

    @GetMapping("/requirements")
    public String requirementsForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        NgoProfile ngo = userService.getNgoProfile(user);

        NgoRequirementDto dto = new NgoRequirementDto();
        dto.setOrganizationName(ngo.getOrganizationName());
        dto.setContactPerson(ngo.getContactPerson());
        dto.setDailyCapacityKg(ngo.getDailyCapacityKg());
        dto.setCurrentAvailableCapacityKg(ngo.getCurrentAvailableCapacityKg());
        dto.setPreferredFoodTypes(ngo.getPreferredFoodTypes());
        dto.setPreferredCategories(new ArrayList<>(ngo.getPreferredCategorySet()));
        dto.setOperatingHoursStart(ngo.getOperatingHoursStart());
        dto.setOperatingHoursEnd(ngo.getOperatingHoursEnd());
        dto.setAcceptingDonations(ngo.isAcceptingDonations());
        dto.setServiceRadiusKm(ngo.getServiceRadiusKm());
        dto.setBeneficiariesCount(ngo.getBeneficiariesCount());
        dto.setMissionStatement(ngo.getMissionStatement());

        model.addAttribute("ngo", ngo);
        model.addAttribute("reqDto", dto);
        model.addAttribute("foodTypePreferences", FoodTypePreference.values());
        model.addAttribute("foodCategories", FoodCategory.values());
        return "ngo/requirements";
    }

    @PostMapping("/requirements")
    public String updateRequirements(@Valid @ModelAttribute("reqDto") NgoRequirementDto dto,
                                     BindingResult result,
                                     @AuthenticationPrincipal CustomUserDetails principal,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            User user = userService.getUserById(principal.getUserId());
            model.addAttribute("ngo", userService.getNgoProfile(user));
            model.addAttribute("foodTypePreferences", FoodTypePreference.values());
            model.addAttribute("foodCategories", FoodCategory.values());
            return "ngo/requirements";
        }
        userService.updateNgoRequirements(principal.getUser(), dto);
        redirectAttributes.addFlashAttribute("successMessage", "NGO requirements and capacity updated successfully.");
        return "redirect:/ngo/requirements";
    }

    @PostMapping("/donations/{id}/accept")
    public String acceptDonation(@PathVariable Long id,
                                 @RequestParam(required = false) String notes,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            FoodDonation donation = donationService.acceptDonationByNgo(id, principal.getUser(), notes);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donation '" + donation.getFoodName() + "' accepted! Now assign an available volunteer for pickup.");
            return "redirect:/donations/" + id + "/track";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/ngo/matches";
        }
    }

    @PostMapping("/donations/{id}/reject")
    public String rejectDonation(@PathVariable Long id,
                                 @RequestParam(required = false) String reason,
                                 @RequestParam(defaultValue = "false") boolean safetyConcern,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            donationService.rejectDonationByNgo(id, principal.getUser(), reason, safetyConcern);
            redirectAttributes.addFlashAttribute("successMessage",
                    safetyConcern ? "Donation rejected due to safety concern. Admin has been alerted."
                            : "Match declined. System automatically offered this donation to the next eligible NGO.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/ngo/matches";
    }

    @PostMapping("/donations/{id}/assign")
    public String assignVolunteer(@PathVariable Long id,
                                  @RequestParam Long volunteerId,
                                  @RequestParam(required = false) String pickupNotes,
                                  @AuthenticationPrincipal CustomUserDetails principal,
                                  RedirectAttributes redirectAttributes) {
        try {
            assignmentService.assignVolunteer(id, volunteerId, principal.getUser(), pickupNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Volunteer assigned successfully and notified.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/donations/" + id + "/track";
    }

    @PostMapping("/donations/{id}/confirm-delivery")
    public String confirmDelivery(@PathVariable Long id,
                                  @RequestParam(required = false) String confirmationNotes,
                                  @AuthenticationPrincipal CustomUserDetails principal,
                                  RedirectAttributes redirectAttributes) {
        try {
            assignmentService.confirmDeliveryByNgo(id, principal.getUser(), confirmationNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Delivery confirmed and donation marked Completed!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/donations/" + id + "/track";
    }
}
