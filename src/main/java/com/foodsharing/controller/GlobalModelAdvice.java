package com.foodsharing.controller;

import com.foodsharing.entity.User;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.foodsharing.controller")
public class GlobalModelAdvice {

    private final NotificationService notificationService;

    public GlobalModelAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void populateCommonAttributes(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails details) {
            User currentUser = details.getUser();
            model.addAttribute("currentUser", currentUser);
            model.addAttribute("unreadNotificationCount", notificationService.getUnreadCount(currentUser));
            model.addAttribute("recentNotifications", notificationService.getRecentNotifications(currentUser));
        }
    }
}
