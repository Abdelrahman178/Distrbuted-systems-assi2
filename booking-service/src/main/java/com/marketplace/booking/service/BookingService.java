package com.marketplace.booking.service;

import com.marketplace.booking.config.RabbitMQConfig;
import com.marketplace.booking.entity.Booking;
import com.marketplace.booking.repository.BookingRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookingService {

    private final BookingRepository bookingRepo;
    private final RabbitTemplate rabbitTemplate;
    private final RestTemplate restTemplate;

    @Value("${user.service.url}")
    private String userServiceUrl;

    @Value("${offer.service.url}")
    private String offerServiceUrl;

    public BookingService(BookingRepository bookingRepo, RabbitTemplate rabbitTemplate) {
        this.bookingRepo = bookingRepo;
        this.rabbitTemplate = rabbitTemplate;
        this.restTemplate = new RestTemplate();
    }

    /**
     * Initiates a booking request.
     * Publishes to RabbitMQ for async processing.
     */
    public Booking initiateBooking(Long customerId, Long offerId) {
        // Fetch offer details from offer-service
        Map offerData = fetchOffer(offerId);
        if (offerData == null) {
            throw new IllegalArgumentException("Offer not found: " + offerId);
        }

        String offerStatus = (String) offerData.get("status");
        if (!"ACTIVE".equals(offerStatus)) {
            throw new IllegalArgumentException("Offer is not available. Current status: " + offerStatus);
        }

        // Fetch customer details from user-service
        Map customerData = fetchUser(customerId);
        if (customerData == null) {
            throw new IllegalArgumentException("Customer not found: " + customerId);
        }

        // Extract offer details
        double price = ((Number) offerData.get("price")).doubleValue();
        Map categoryMap = (Map) offerData.get("category");
        String categoryName = (String) categoryMap.get("name");
        Long providerId = ((Number) offerData.get("providerId")).longValue();
        String providerUsername = (String) offerData.get("providerUsername");
        String customerUsername = (String) customerData.get("username");

        // Create booking in PENDING state
        Booking booking = new Booking();
        booking.setCustomerId(customerId);
        booking.setCustomerUsername(customerUsername);
        booking.setOfferId(offerId);
        booking.setProviderId(providerId);
        booking.setProviderUsername(providerUsername);
        booking.setCategoryName(categoryName);
        booking.setAmount(price);
        booking.setStatus("PENDING");
        booking = bookingRepo.save(booking);

        // Publish booking request to RabbitMQ for async processing
        Map<String, Object> message = new HashMap<>();
        message.put("bookingId", booking.getId());
        message.put("customerId", customerId);
        message.put("customerUsername", customerUsername);
        message.put("offerId", offerId);
        message.put("providerId", providerId);
        message.put("providerUsername", providerUsername);
        message.put("categoryName", categoryName);
        message.put("amount", price);

        rabbitTemplate.convertAndSend(
            RabbitMQConfig.BOOKING_EXCHANGE,
            RabbitMQConfig.BOOKING_REQUEST_KEY,
            message
        );

        return booking;
    }

    /**
     * Processes a booking request from RabbitMQ.
     * Verifies wallet balance, deducts funds, confirms or rejects.
     */
    public void processBookingRequest(Map<String, Object> message) {
        Long bookingId = ((Number) message.get("bookingId")).longValue();
        Long customerId = ((Number) message.get("customerId")).longValue();
        Long offerId = ((Number) message.get("offerId")).longValue();
        double amount = ((Number) message.get("amount")).doubleValue();

        Booking booking = bookingRepo.findById(bookingId).orElse(null);
        if (booking == null) return;

        // Try to deduct funds from customer wallet
        boolean deducted = deductWallet(customerId, amount);

        if (deducted) {
            // Mark offer as BOOKED in offer-service
            boolean offerUpdated = updateOfferStatus(offerId, "BOOKED");

            if (offerUpdated) {
                // Confirm booking
                booking.setStatus("CONFIRMED");
                booking.setUpdatedAt(LocalDateTime.now());
                bookingRepo.save(booking);

                // Send confirmation notifications asynchronously
                Map<String, Object> confirmMsg = new HashMap<>(message);
                confirmMsg.put("bookingId", bookingId);
                confirmMsg.put("status", "CONFIRMED");
                confirmMsg.put("message", "Your booking has been confirmed!");

                rabbitTemplate.convertAndSend(
                    RabbitMQConfig.BOOKING_EXCHANGE,
                    RabbitMQConfig.BOOKING_CONFIRMED_KEY,
                    confirmMsg
                );
            } else {
                // Offer update failed — rollback wallet
                refundWallet(customerId, amount);
                rejectBooking(booking, message, "Offer is no longer available");
            }
        } else {
            // Insufficient balance — reject
            rejectBooking(booking, message, "Insufficient wallet balance");
        }
    }

    private void rejectBooking(Booking booking, Map<String, Object> message, String reason) {
        booking.setStatus("REJECTED");
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepo.save(booking);

        Map<String, Object> rejectMsg = new HashMap<>(message);
        rejectMsg.put("bookingId", booking.getId());
        rejectMsg.put("status", "REJECTED");
        rejectMsg.put("reason", reason);
        rejectMsg.put("message", "Your booking was rejected: " + reason);

        rabbitTemplate.convertAndSend(
            RabbitMQConfig.BOOKING_EXCHANGE,
            RabbitMQConfig.BOOKING_REJECTED_KEY, // routes to booking.rejected.queue
            rejectMsg
        );
    }

    public List<Booking> getAllBookings() {
        return bookingRepo.findAll();
    }

    public List<Booking> getCustomerBookings(Long customerId) {
        return bookingRepo.findByCustomerId(customerId);
    }

    public List<Booking> getProviderBookings(Long providerId) {
        return bookingRepo.findByProviderId(providerId);
    }

    // --- REST calls to other services ---

    private Map fetchOffer(Long offerId) {
        try {
            ResponseEntity<Map> resp = restTemplate.getForEntity(
                offerServiceUrl + "/offers/" + offerId, Map.class);
            return resp.getStatusCode().is2xxSuccessful() ? resp.getBody() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private Map fetchUser(Long userId) {
        try {
            ResponseEntity<Map> resp = restTemplate.getForEntity(
                userServiceUrl + "/users/" + userId, Map.class);
            return resp.getStatusCode().is2xxSuccessful() ? resp.getBody() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean deductWallet(Long customerId, double amount) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("amount", amount);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> resp = restTemplate.postForEntity(
                userServiceUrl + "/users/" + customerId + "/wallet/deduct", entity, Map.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (HttpClientErrorException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void refundWallet(Long customerId, double amount) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("amount", amount);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(
                userServiceUrl + "/users/" + customerId + "/wallet/refund", entity, Map.class);
        } catch (Exception ignored) {}
    }

    private boolean updateOfferStatus(Long offerId, String status) {
        try {
            Map<String, String> body = new HashMap<>();
            body.put("status", status);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> resp = restTemplate.exchange(
                offerServiceUrl + "/offers/" + offerId + "/status",
                HttpMethod.PATCH, entity, Map.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }
}
