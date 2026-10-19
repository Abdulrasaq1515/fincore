package com.fincore.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String FRAUD_QUEUE = "fraud.analysis";
    public static final String FRAUD_EXCHANGE = "fraud";

    @Bean
    public DirectExchange fraudExchange() {
        return new DirectExchange(FRAUD_EXCHANGE);
    }

    @Bean
    public Queue fraudQueue() {
        return QueueBuilder.durable(FRAUD_QUEUE).build();
    }

    @Bean
    public Binding fraudBinding(Queue fraudQueue, DirectExchange fraudExchange) {
        return BindingBuilder.bind(fraudQueue).to(fraudExchange).with(FRAUD_QUEUE);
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
