package com.marketplace.notification.messaging;

import com.marketplace.notification.config.RabbitMQConfig;
import com.marketplace.notification.entity.Notification;
import com.marketplace.notification.repository.NotificationRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listens for booking confirmation and rejection events from RabbitMQ.
 * Persists notifications for both customers and providers.
 */
@Component
public class NotificationListener {

    private final NotificationRepository notificationRepo;

    public NotificationListener(NotificationRepository notificationRepo) {
        this.notificationRepo = notificationRepo;
    }

    // Confirmed — notify both customer and provider
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_CUSTOMER_QUEUE)
    public void handleCustomerNotification(Map<String, Object> message) {
        String status = (String) message.get("status");
        if (!"CONFIRMED".equals(status)) return;

        Notification n = new Notification();
        n.setRecipientType("CUSTOMER");
        n.setRecipientId(((Number) message.get("customerId")).longValue());
        n.setRecipientUsername((String) message.get("customerUsername"));
        n.setBookingId(((Number) message.get("bookingId")).longValue());
        n.setStatus("CONFIRMED");
        n.setCategoryName((String) message.get("categoryName"));
        n.setAmount(((Number) message.get("amount")).doubleValue());
        n.setMessage("Your booking for " + message.get("categoryName") + " has been confirmed! Amount charged: $" + message.get("amount"));
        notificationRepo.save(n);
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_PROVIDER_QUEUE)
    public void handleProviderNotification(Map<String, Object> message) {
        String status = (String) message.get("status");
        if (!"CONFIRMED".equals(status)) return;

        Notification n = new Notification();
        n.setRecipientType("PROVIDER");
        n.setRecipientId(((Number) message.get("providerId")).longValue());
        n.setRecipientUsername((String) message.get("providerUsername"));
        n.setBookingId(((Number) message.get("bookingId")).longValue());
        n.setStatus("CONFIRMED");
        n.setCategoryName((String) message.get("categoryName"));
        n.setAmount(((Number) message.get("amount")).doubleValue());
        n.setMessage("You have a new booking for " + message.get("categoryName") + " from customer: " + message.get("customerUsername"));
        notificationRepo.save(n);
    }

    // Rejected — notify customer only
    @RabbitListener(queues = RabbitMQConfig.BOOKING_REJECTED_QUEUE)
    public void handleRejectedNotification(Map<String, Object> message) {
        Notification n = new Notification();
        n.setRecipientType("CUSTOMER");
        n.setRecipientId(((Number) message.get("customerId")).longValue());
        n.setRecipientUsername((String) message.get("customerUsername"));
        n.setBookingId(((Number) message.get("bookingId")).longValue());
        n.setStatus("REJECTED");
        n.setCategoryName((String) message.get("categoryName"));
        n.setAmount(((Number) message.get("amount")).doubleValue());
        n.setReason((String) message.get("reason"));
        n.setMessage("Your booking was rejected: " + message.get("reason"));
        notificationRepo.save(n);
    }
}
