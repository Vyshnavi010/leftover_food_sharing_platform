package com.foodsharing.service;

import com.foodsharing.entity.Notification;
import com.foodsharing.entity.User;
import com.foodsharing.entity.enums.NotificationType;
import com.foodsharing.entity.enums.Role;
import com.foodsharing.exception.ResourceNotFoundException;
import com.foodsharing.repository.NotificationRepository;
import com.foodsharing.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Notification notifyUser(User user, String title, String message,
                                   NotificationType type, String referenceType,
                                   Long referenceId, String linkUrl) {
        if (user == null) {
            return null;
        }
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type != null ? type : NotificationType.INFO);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);
        n.setLinkUrl(linkUrl);
        n.setRead(false);
        return notificationRepository.save(n);
    }

    @Transactional
    public void notifyAdmins(String title, String message, NotificationType type,
                             String referenceType, Long referenceId, String linkUrl) {
        List<User> admins = userRepository.findByRoleOrderByCreatedAtDesc(Role.ADMIN);
        for (User admin : admins) {
            notifyUser(admin, title, message, type, referenceType, referenceId, linkUrl);
        }
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(User user) {
        return notificationRepository.findByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Notification> getRecentNotifications(User user) {
        return notificationRepository.findTop10ByUserOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User user) {
        return notificationRepository.countByUserAndReadFalse(user);
    }

    @Transactional
    public void markAsRead(Long notificationId, User user) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!notification.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to notification.");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(User user) {
        notificationRepository.markAllReadByUser(user);
    }
}
