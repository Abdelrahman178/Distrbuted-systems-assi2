package com.marketplace.notification.controller;

import com.marketplace.notification.entity.Notification;
import com.marketplace.notification.repository.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepo;

    public NotificationController(NotificationRepository notificationRepo) {
        this.notificationRepo = notificationRepo;
    }

    // GET /api/notifications — All notifications (admin)
    @GetMapping
    public List<Notification> getAllNotifications() {
        return notificationRepo.findAll();
    }

    // GET /api/notifications/customer/{customerId}
    @GetMapping("/customer/{customerId}")
    public List<Notification> getCustomerNotifications(@PathVariable Long customerId) {
        return notificationRepo.findByRecipientIdAndRecipientType(customerId, "CUSTOMER");
    }

    // GET /api/notifications/provider/{providerId}
    @GetMapping("/provider/{providerId}")
    public List<Notification> getProviderNotifications(@PathVariable Long providerId) {
        return notificationRepo.findByRecipientIdAndRecipientType(providerId, "PROVIDER");
    }

    // GET /api/notifications/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Notification> getNotification(@PathVariable Long id) {
        return notificationRepo.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    // PATCH /api/notifications/{id}/read — Mark as read
    @PatchMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable Long id) {
        return notificationRepo.findById(id).map(n -> {
            n.setRead(true);
            return ResponseEntity.ok(notificationRepo.save(n));
        }).orElse(ResponseEntity.notFound().build());
    }
}
