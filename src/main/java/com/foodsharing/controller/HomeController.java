package com.foodsharing.controller;

import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.AnalyticsService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final AnalyticsService analyticsService;

    public HomeController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("stats", analyticsService.getPublicPlatformStats());
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("stats", analyticsService.getPublicPlatformStats());
        return "about";
    }

    @GetMapping("/dashboard")
    public String redirectDashboard(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
            return "redirect:/login";
        }
        return switch (details.getUser().getRole()) {
            case ADMIN -> "redirect:/admin/dashboard";
            case DONOR -> "redirect:/donor/dashboard";
            case NGO -> "redirect:/ngo/dashboard";
            case VOLUNTEER -> "redirect:/volunteer/dashboard";
        };
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "You do not have permission to access this dashboard or resource.");
        return "error";
    }
}
