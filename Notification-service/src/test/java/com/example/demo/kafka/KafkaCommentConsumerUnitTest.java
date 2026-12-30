package com.example.demo.kafka;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.emailService.EmailService;
import com.example.demo.feignclients.PostFeignClient;
import com.example.demo.feignclients.UserFeignClient;
import com.example.demo.utility.KafkaEvent;

@ExtendWith(MockitoExtension.class)
class KafkaCommentConsumerUnitTest {

	@Mock
	private PostFeignClient postFeignClient;
	@Mock
	private EmailService emailService;
	@Mock
	private UserFeignClient userFeignClient;

	@InjectMocks
	private KafkaCommentConsumer consumer;

	@Test
	void handleCommentEventSkipsGracefullyWhenPostIsNull() {
		CommentEvent event = new CommentEvent();
		event.setPostId(10L);
		event.setEventType(KafkaEvent.CREATED.name());

		when(postFeignClient.findBypostId(10L)).thenReturn(null);

		consumer.handleCommentEvent(event);

		verify(userFeignClient, never()).findByUserId(10L);
		verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
	}
}
