package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.example.demo.dto.PostDto;
import com.example.demo.dto.UserDto;
import com.example.demo.entity.Post;
import com.example.demo.entity.PostLike;
import com.example.demo.feignclients.UserFeignClient;
import com.example.demo.kafka.KafkaPostEventProducer;
import com.example.demo.repository.PostLikeRepository;
import com.example.demo.repository.PostRepository;
import com.example.demo.utility.PostStatus;

@ExtendWith(MockitoExtension.class)
class PostServiceImplUnitTest {

	@Mock
	private PostRepository postRepository;
	@Mock
	private PostLikeRepository likeRepository;
	@Mock
	private KafkaPostEventProducer eventProducer;
	@Mock
	private UserFeignClient userClient;

	@InjectMocks
	private PostServiceImpl postService;

	@Test
	void addLikeUsesCallerUserIdNotPostAuthorId() {
		Post post = new Post();
		post.setPostId(10L);
		post.setAuthorId(99L);
		post.setLikeCount(0);

		UserDto caller = new UserDto();
		caller.setUserId(42L);
		caller.setUsername("reader");

		Authentication auth = new UsernamePasswordAuthenticationToken(
				"reader", null, List.of(new SimpleGrantedAuthority("POST_LIKE")));

		when(postRepository.findById(10L)).thenReturn(Optional.of(post));
		when(userClient.findByUsername("reader")).thenReturn(caller);
		when(likeRepository.findByPostAndUserId(post, 42L)).thenReturn(Optional.empty());
		when(postRepository.save(any(Post.class))).thenAnswer(inv -> inv.getArgument(0));

		Post result = postService.addLike(10L, new PostLike(), auth);

		assertEquals(1, result.getLikeCount());
		verify(likeRepository).findByPostAndUserId(post, 42L);
		verify(likeRepository).save(any(PostLike.class));
	}

	@Test
	void updatePostResolvesCallerUserIdOnlyOnce() {
		Post post = new Post();
		post.setPostId(10L);
		post.setAuthorId(42L);
		post.setStatus(PostStatus.DRAFT);

		UserDto caller = new UserDto();
		caller.setUserId(42L);
		caller.setUsername("author");

		PostDto dto = new PostDto();
		dto.setTitle("Updated");
		dto.setSlug("updated");
		dto.setContent("Updated content");
		dto.setStatus(PostStatus.PUBLISHED);

		Authentication auth = new UsernamePasswordAuthenticationToken(
				"author", null, List.of(new SimpleGrantedAuthority("POST_UPDATE_OWN")));

		when(postRepository.findById(10L)).thenReturn(Optional.of(post));
		when(userClient.findByUsername("author")).thenReturn(caller);
		when(postRepository.save(any(Post.class))).thenAnswer(inv -> inv.getArgument(0));

		Post updated = postService.updatePost(10L, dto, auth);

		assertNotNull(updated);
		verify(userClient, times(1)).findByUsername("author");
	}

	@Test
	void findAllPostPagedMapsToPostDto() {
		Post post = new Post();
		post.setPostId(1L);
		post.setTitle("Hello");
		post.setSlug("hello");
		post.setContent("World");
		post.setAuthorId(42L);
		post.setStatus(PostStatus.PUBLISHED);

		PageRequest pageable = PageRequest.of(0, 10);
		when(postRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(post), pageable, 1));

		Page<PostDto> result = postService.findAllPost(pageable);

		assertEquals(1, result.getTotalElements());
		assertEquals("Hello", result.getContent().get(0).getTitle());
	}

	@Test
	void deleteAllPostByUserIdDeletesLikesBeforePosts() {
		postService.deleteAllPostByUserId(42L);

		verify(likeRepository).deleteByPostAuthorId(42L);
		verify(postRepository).deleteAllByauthorId(42L);
	}
}
