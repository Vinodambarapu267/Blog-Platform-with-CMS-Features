package com.example.demo.kafka;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.demo.service.PostService;
import com.example.demo.utility.KafkaEvent;

@Component
public class KafkaUserEventConsumer {
	private final PostService postService;

	public KafkaUserEventConsumer(PostService postService) {
		this.postService = postService;
	}

	@KafkaListener(topics = "user-deleted", groupId = "post-service-user-group")
	public void handleUserEvent(UserEvent event) {
		if (event == null || event.getUserId() == null || event.getEventType() == null) {
			return;
		}
		if (KafkaEvent.DELETED.name().equals(event.getEventType())) {
			postService.deleteAllPostByUserId(event.getUserId());
		}
	}
}
