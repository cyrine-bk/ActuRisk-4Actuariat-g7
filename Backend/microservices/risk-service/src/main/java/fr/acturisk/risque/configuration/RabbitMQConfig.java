package fr.acturisk.risque.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** risk-service publie seulement : il ne déclare que l’exchange commun, pas de file. */
@Configuration
public class RabbitMQConfig {
    public static final String EXCHANGE = "acturisk.events";

    @Bean
    public TopicExchange acturiskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
