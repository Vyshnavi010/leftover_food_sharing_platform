package com.foodsharing.controller;

import com.foodsharing.dto.DonationFormDto;
import com.foodsharing.entity.DonorProfile;
import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.User;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.DonationService;
import com.foodsharing.service.UserService;
import com.foodsharing.util.ImpactCalculatorUtil;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Controller
@RequestMapping("/donor")
public class DonorController {

    private final UserService userService;
    private final DonationService donationService;
    private final ImpactCalculatorUtil impactCalculator;

    public DonorController(UserService userService,
                           DonationService donationService,
                           ImpactCalculatorUtil impactCalculator) {
        this.userService = userService;
        this.donationService = donationService;
        this.impactCalculator = impactCalculator;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        DonorProfile donor = userService.getDonorProfile(user);
        List<FoodDonation> donations = donationService.getDonationsByDonor(donor);

        long activeCount = donations.stream().filter(d -> !d.getStatus().isTerminal()).count();
        long completedCount = donations.stream().filter(d -> d.getStatus() == DonationStatus.COMPLETED || d.getStatus() == DonationStatus.DELIVERED).count();
        long expiredCount = donations.stream().filter(d -> d.getStatus() == DonationStatus.EXPIRED).count();
        BigDecimal totalKg = donations.stream()
                .filter(d -> d.getStatus() != DonationStatus.CANCELLED && d.getStatus() != DonationStatus.EXPIRED && d.getStatus() != DonationStatus.REJECTED)
                .map(FoodDonation::getQuantityKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("donor", donor);
        model.addAttribute("donations", donations.stream().limit(8).toList());
        model.addAttribute("totalDonations", donations.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("expiredCount", expiredCount);
        model.addAttribute("totalDonatedKg", totalKg);
        model.addAttribute("estimatedMeals", impactCalculator.estimateMeals(totalKg));
        model.addAttribute("co2SavedKg", impactCalculator.estimateCo2SavedKg(totalKg));
        model.addAttribute("waterSavedLiters", impactCalculator.estimateWaterSavedLiters(totalKg));
        return "donor/dashboard";
    }

    @GetMapping("/donations/new")
    public String newDonationForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getUserById(principal.getUserId());
        DonationFormDto dto = new DonationFormDto();
        dto.setPreparedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES).minusMinutes(30));
        dto.setPickupDeadline(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES).plusHours(5));
        dto.setPickupAddress(user.getAddress());
        dto.setCity(user.getCity() != null ? user.getCity() : "Warangal");
        dto.setLatitude(user.getLatitude() != null ? user.getLatitude() : new BigDecimal("17.9689010"));
        dto.setLongitude(user.getLongitude() != null ? user.getLongitude() : new BigDecimal("79.5940540"));
        dto.setFoodType(FoodType.VEG);
        dto.setCategory(FoodCategory.COOKED_MEAL);
        dto.setStorageCondition(StorageCondition.HOT);
        dto.setAllergenInfo("None known");

        model.addAttribute("donationForm", dto);
        populateFormEnums(model);
        return "donor/new-donation";
    }

    @PostMapping("/donations/new")
    public String createDonation(@Valid @ModelAttribute("donationForm") DonationFormDto dto,
                                 BindingResult result,
                                 @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (dto.getPreparedAt() != null && dto.getPickupDeadline() != null
                && !dto.getPickupDeadline().isAfter(dto.getPreparedAt())) {
            result.rejectValue("pickupDeadline", "invalid", "Pickup deadline must be after preparation time.");
        }
        if (result.hasErrors()) {
            populateFormEnums(model);
            return "donor/new-donation";
        }
        try {
            FoodDonation created = donationService.createDonation(principal.getUser(), dto, imageFile);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donation '" + created.getFoodName() + "' posted! Smart NGO matching completed with status: "
                            + created.getStatus().getDisplayName() + ".");
            return "redirect:/donations/" + created.getId() + "/track";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormEnums(model);
            return "donor/new-donation";
        }
    }

    @GetMapping("/donations")
    public String myDonations(@RequestParam(required = false) String status,
                              @RequestParam(required = false) String q,
                              @AuthenticationPrincipal CustomUserDetails principal,
                              Model model) {
        User user = userService.getUserById(principal.getUserId());
        DonorProfile donor = userService.getDonorProfile(user);
        List<FoodDonation> all = donationService.getDonationsByDonor(donor);

        List<FoodDonation> filtered = all.stream()
                .filter(d -> status == null || status.isBlank() || d.getStatus().name().equalsIgnoreCase(status))
                .filter(d -> q == null || q.isBlank() || d.getFoodName().toLowerCase().contains(q.toLowerCase()))
                .toList();

        model.addAttribute("donor", donor);
        model.addAttribute("donations", filtered);
        model.addAttribute("statuses", DonationStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("query", q);
        return "donor/my-donations";
    }

    @PostMapping("/donations/{id}/cancel")
    public String cancelDonation(@PathVariable Long id,
                                 @RequestParam(required = false) String reason,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            donationService.cancelDonation(id, principal.getUser(), reason);
            redirectAttributes.addFlashAttribute("successMessage", "Donation cancelled successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/donor/donations";
    }

    private void populateFormEnums(Model model) {
        model.addAttribute("categories", FoodCategory.values());
        model.addAttribute("foodTypes", FoodType.values());
        model.addAttribute("storageConditions", StorageCondition.values());
    }
}
