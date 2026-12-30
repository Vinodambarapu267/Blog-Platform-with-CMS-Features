package com.example.demo.entity;

import java.io.Serializable;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "post_like", uniqueConstraints = {
		@UniqueConstraint(name = "uk_post_like_post_user", columnNames = { "post_id", "userId" })
}, indexes = {
		@Index(name = "idx_post_like_user_id", columnList = "userId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostLike implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long likeId;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "post_id", nullable = false)
	private Post post;
	@Column(nullable = false)
	private Long userId;
	@CreationTimestamp
	@Column(nullable = false)
	private Instant createdAt;

}
