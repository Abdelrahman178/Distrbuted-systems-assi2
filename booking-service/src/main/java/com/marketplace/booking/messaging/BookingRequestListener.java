package com.marketplace.booking.messaging;

import com.marketplace.booking.config.RabbitMQConfig;
import com.marketplace.booking.service.BookingService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listens for booking requests from RabbitMQ and processes them asynchronously.
 */
@Component
public class BookingRequestListener {

    private final BookingService bookingService;

    public BookingRequestListener(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @RabbitListener(queues = RabbitMQConfig.BOOKING_REQUEST_QUEUE)
    public void handleBookingRequest(Map<String, Object> message) {
        bookingService.processBookingRequest(message);
    }
}
