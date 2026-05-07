package com.marketplace.booking.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String BOOKING_EXCHANGE = "booking.exchange";

    // Routing keys
    public static final String BOOKING_REQUEST_KEY = "booking.request";
    public static final String BOOKING_CONFIRMED_KEY = "booking.confirmed";
    public static final String BOOKING_REJECTED_KEY = "booking.rejected";

    // Queues
    public static final String BOOKING_REQUEST_QUEUE = "booking.request.queue";
    public static final String NOTIFICATION_CUSTOMER_QUEUE = "notification.customer.queue";
    public static final String NOTIFICATION_PROVIDER_QUEUE = "notification.provider.queue";
    public static final String BOOKING_REJECTED_QUEUE = "booking.rejected.queue";

    @Bean
    public TopicExchange bookingExchange() {
        return new TopicExchange(BOOKING_EXCHANGE);
    }

    @Bean
    public Queue bookingRequestQueue() {
        return new Queue(BOOKING_REQUEST_QUEUE, true);
    }

    @Bean
    public Queue notificationCustomerQueue() {
        return new Queue(NOTIFICATION_CUSTOMER_QUEUE, true);
    }

    @Bean
    public Queue notificationProviderQueue() {
        return new Queue(NOTIFICATION_PROVIDER_QUEUE, true);
    }

    @Bean
    public Queue bookingRejectedQueue() {
        return new Queue(BOOKING_REJECTED_QUEUE, true);
    }

    @Bean
    public Binding bookingRequestBinding() {
        return BindingBuilder.bind(bookingRequestQueue())
            .to(bookingExchange())
            .with(BOOKING_REQUEST_KEY);
    }

    @Bean
    public Binding notificationCustomerBinding() {
        return BindingBuilder.bind(notificationCustomerQueue())
            .to(bookingExchange())
            .with(BOOKING_CONFIRMED_KEY);
    }

    @Bean
    public Binding notificationProviderBinding() {
        return BindingBuilder.bind(notificationProviderQueue())
            .to(bookingExchange())
            .with(BOOKING_CONFIRMED_KEY);
    }

    @Bean
    public Binding bookingRejectedBinding() {
        return BindingBuilder.bind(bookingRejectedQueue())
            .to(bookingExchange())
            .with(BOOKING_REJECTED_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
