package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.example.demo.dto.CommentDto;
import com.example.demo.dto.UserDto;
import com.example.demo.entity.Comment;
import com.example.demo.feignclients.UserFeignClient;
import com.example.demo.kafka.KafkaCommentProducer;
import com.example.demo.repository.CommentRepository;
import com.example.demo.utility.CommentStatus;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplUnitTest {

	@Mock
	private CommentRepository commentRepository;
	@Mock
	private KafkaCommentProducer commentKafkaProducer;
	@Mock
	private UserFeignClient userClient;

	@InjectMocks
	private CommentServiceImpl commentService;

	@Test
	void updateCommentPreservesAuthorCreatedAtAndStatus() {
		Instant originalCreatedAt = Instant.now().minusSeconds(60);
		Comment existing = new Comment();
		existing.setCommentId(5L);
		existing.setPostId(10L);
		existing.setAuthorId(42L);
		existing.setContent("Old");
		existing.setStatus(CommentStatus.APPROVED);
		existing.setCreatedAt(originalCreatedAt);

		UserDto caller = new UserDto();
		caller.setUserId(42L);
		caller.setUsername("reader");

		CommentDto dto = new CommentDto();
		dto.setAuthorId(999L); // should be ignored
		dto.setContent("Edited");

		Authentication auth = new UsernamePasswordAuthenticationToken(
				"reader", null, List.of(new SimpleGrantedAuthority("COMMENT_UPDATE_OWN")));

		when(commentRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(userClient.findByUsername("reader")).thenReturn(caller);
		when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

		Comment updated = commentService.updateComment(5L, dto, auth);

		assertEquals(42L, updated.getAuthorId());
		assertEquals(originalCreatedAt, updated.getCreatedAt());
		assertEquals(CommentStatus.APPROVED, updated.getStatus());
		assertEquals("Edited", updated.getContent());
	}

	@Test
	void findByAuthorIdDelegatesToOrderedRepositoryQuery() {
		Comment c = new Comment();
		c.setCommentId(1L);
		c.setAuthorId(42L);
		when(commentRepository.findAllByAuthorIdOrderByCreatedAtDesc(42L)).thenReturn(List.of(c));

		List<Comment> result = commentService.findByAuthorId(42L);

		assertEquals(1, result.size());
		verify(commentRepository).findAllByAuthorIdOrderByCreatedAtDesc(42L);
	}
}
