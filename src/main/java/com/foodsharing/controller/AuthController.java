package com.foodsharing.controller;

import com.foodsharing.dto.RegisterDto;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid email or password, or your account has been deactivated.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been signed out securely.");
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam(required = false) Role role, Model model) {
        RegisterDto dto = new RegisterDto();
        if (role != null && role != Role.ADMIN) {
            dto.setRole(role);
        }
        model.addAttribute("registerDto", dto);
        populateRegistrationEnums(model);
        return "auth/register";
    }

    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("registerDto") RegisterDto dto,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (dto.getRole() == Role.ADMIN) {
            result.rejectValue("role", "invalid", "Cannot register as Administrator.");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Passwords do not match.");
        }
        if (dto.getRole() == Role.NGO) {
            if (dto.getNgoOrganizationName() == null || dto.getNgoOrganizationName().isBlank()) {
                result.rejectValue("ngoOrganizationName", "required", "NGO organization name is required.");
            }
            if (dto.getRegistrationNumber() == null || dto.getRegistrationNumber().isBlank()) {
                result.rejectValue("registrationNumber", "required", "Registration number is required for NGO verification.");
            }
        }

        if (result.hasErrors()) {
            populateRegistrationEnums(model);
            return "auth/register";
        }

        try {
            userService.registerUser(dto);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Please sign in."
                            + (dto.getRole() == Role.NGO ? " Your NGO verification is pending admin approval." : ""));
            return "redirect:/login";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRegistrationEnums(model);
            return "auth/register";
        }
    }

    private void populateRegistrationEnums(Model model) {
        model.addAttribute("donorTypes", DonorType.values());
        model.addAttribute("foodTypePreferences", FoodTypePreference.values());
        model.addAttribute("foodCategories", FoodCategory.values());
        model.addAttribute("vehicleTypes", VehicleType.values());
    }
}
