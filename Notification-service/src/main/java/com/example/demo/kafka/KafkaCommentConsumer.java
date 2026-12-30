package com.example.demo.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.demo.dto.PostDto;
import com.example.demo.dto.UserDto;
import com.example.demo.emailService.EmailService;
import com.example.demo.feignclients.PostFeignClient;
import com.example.demo.feignclients.UserFeignClient;
import com.example.demo.utility.KafkaEvent;

@Component
public class KafkaCommentConsumer {
	private static final Logger log = LoggerFactory.getLogger(KafkaCommentConsumer.class);

	private final PostFeignClient postFeignClient;
	private final EmailService emailService;
	private final UserFeignClient userFeignClient;

	public KafkaCommentConsumer(PostFeignClient postFeignClient, EmailService emailService,
			UserFeignClient userFeignClient) {
		this.postFeignClient = postFeignClient;
		this.emailService = emailService;
		this.userFeignClient = userFeignClient;
	}

	@KafkaListener(topics = { "comment-created", "comment-moderated" }, groupId = "notification-comment-group")
	public void handleCommentEvent(CommentEvent event) {
		if (event == null || event.getPostId() == null || !KafkaEvent.CREATED.name().equals(event.getEventType())) {
			return;
		}
		PostDto post = postFeignClient.findBypostId(event.getPostId());
		if (post == null || post.getAuthorId() == null || !event.getPostId().equals(post.getPostId())) {
			log.warn("Skipping comment notification: post or author missing for postId={}", event.getPostId());
			return;
		}
		UserDto user = userFeignClient.findByUserId(post.getAuthorId());
		if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
			log.warn("Skipping comment notification: user email missing for authorId={}", post.getAuthorId());
			return;
		}

		emailService.sendEmail(user.getEmail(), "New comment on your post",
				"You have a new comment.\n" + event.getContent() + "\nPosted by user: " + event.getAuthorId());
	}

}
