package com.example.demo.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.example.demo.utility.PostStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "posts", indexes = {
		@Index(name = "idx_posts_author_id", columnList = "authorId"),
		@Index(name = "idx_posts_status_published", columnList = "status, publishedAt"),
		@Index(name = "idx_posts_category_id", columnList = "categoryId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Post implements Serializable{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long postId;
	@Column(nullable = false)
	private String title;
	@Column(nullable = false, unique = true)
	private String slug;
	@Column(nullable = false)
	private String content;
	@Column(nullable = true)
	private String excerpt;
	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private PostStatus status = PostStatus.PUBLISHED;
	@Column(nullable = false)
	private Long authorId;
	@Column(nullable = true)
	private Long categoryId;
	private Integer viewCount;
	private Integer likeCount;
	@CreationTimestamp
	@Column(nullable = true)
	private LocalDateTime publishedAt;
	@CreationTimestamp
	@Column(nullable = false)
	private LocalDateTime createdAt;
	@UpdateTimestamp
	@Column(nullable = false)
	private LocalDateTime updatedAt;

}
