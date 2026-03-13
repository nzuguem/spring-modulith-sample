package fr.example.core.configuration.event;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfiguration {

    @Bean
    public NewTopic notifications() {
        return TopicBuilder.name("establishment-deleted")
                .partitions(2)
                .replicas(1)
                .build();
    }
}
