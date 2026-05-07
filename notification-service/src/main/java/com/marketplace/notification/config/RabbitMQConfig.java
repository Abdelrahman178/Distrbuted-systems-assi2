package com.marketplace.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String NOTIFICATION_CUSTOMER_QUEUE = "notification.customer.queue";
    public static final String NOTIFICATION_PROVIDER_QUEUE = "notification.provider.queue";
    public static final String BOOKING_REJECTED_QUEUE = "booking.rejected.queue";
    public static final String BOOKING_EXCHANGE = "booking.exchange";
    public static final String BOOKING_REJECTED_KEY = "booking.rejected";

    @Bean
    public TopicExchange bookingExchange() {
        return new TopicExchange(BOOKING_EXCHANGE);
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
    public Binding rejectedBinding() {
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
