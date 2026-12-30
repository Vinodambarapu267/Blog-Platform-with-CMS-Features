package com.example.demo.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
	@Bean
	public NewTopic postPublishedTopic() {
		return TopicBuilder.name("post-published").partitions(3).replicas(1).build();
	}

	@Bean
	public NewTopic postUpdatedTopic() {
		return TopicBuilder.name("post-updated").partitions(3).replicas(1).build();
	}

	@Bean
	public NewTopic postDeletedTopic() {
		return TopicBuilder.name("post-deleted").partitions(3).replicas(1).build();
	}
}
