package com.foodsharing.controller;

import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.Notification;
import com.foodsharing.entity.User;
import com.foodsharing.security.CustomUserDetails;
import com.foodsharing.service.DonationService;
import com.foodsharing.service.NotificationService;
import com.foodsharing.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final NotificationService notificationService;
    private final DonationService donationService;
    private final UserService userService;

    public ApiController(NotificationService notificationService,
                         DonationService donationService,
                         UserService userService) {
        this.notificationService = notificationService;
        this.donationService = donationService;
        this.userService = userService;
    }

    @GetMapping("/notifications/unread")
    public Map<String, Object> getUnreadNotifications(@AuthenticationPrincipal CustomUserDetails principal) {
        User user = userService.getUserById(principal.getUserId());
        long count = notificationService.getUnreadCount(user);
        List<Notification> recent = notificationService.getRecentNotifications(user);
        List<Map<String, Object>> items = recent.stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("message", n.getMessage());
            m.put("type", n.getType().name());
            m.put("read", n.isRead());
            m.put("linkUrl", n.getLinkUrl() != null ? n.getLinkUrl() : "/notifications");
            m.put("createdAt", n.getCreatedAt().toString());
            return m;
        }).toList();

        return Map.of("count", count, "items", items);
    }

    @GetMapping("/donations/{id}/status")
    public ResponseEntity<Map<String, Object>> getDonationStatus(@PathVariable Long id,
                                                                 @AuthenticationPrincipal CustomUserDetails principal) {
        User user = userService.getUserById(principal.getUserId());
        FoodDonation donation = donationService.getById(id);
        if (!donationService.canUserViewDonation(user, donation)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", donation.getId());
        res.put("status", donation.getStatus().name());
        res.put("statusDisplay", donation.getStatus().getDisplayName());
        res.put("cssClass", donation.getStatus().getCssClass());
        res.put("stepOrder", donation.getStatus().getStepOrder());
        res.put("updatedAt", donation.getUpdatedAt().toString());
        res.put("acceptedNgo", donation.getAcceptedNgo() != null ? donation.getAcceptedNgo().getOrganizationName() : null);
        return ResponseEntity.ok(res);
    }
}
