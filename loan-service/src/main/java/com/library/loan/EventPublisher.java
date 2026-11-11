package com.library.loan;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    public static final String LOAN_CREATED = "loan.created";
    public static final String LOAN_RETURNED = "loan.returned";
    public static final String BOOK_OUT_OF_STOCK = "book.out-of-stock";

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Publie un événement. Si RabbitMQ est indisponible, l'emprunt n'est pas bloqué. */
    public void publish(String routingKey, LoanEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
            log.info("Événement publié : {} -> {}", routingKey, event);
        } catch (Exception e) {
            log.warn("Échec de publication de {} : {}", routingKey, e.getMessage());
        }
    }
}
