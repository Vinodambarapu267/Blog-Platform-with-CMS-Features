package com.example.demo.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.TagResponse;
import com.example.demo.entity.Tag;
import com.example.demo.exception.TagNotFoundException;
import com.example.demo.repository.TagsRepository;

@Service
@Transactional
public class TagServiceImpl implements TagService {

	private final TagsRepository repository;

	public TagServiceImpl(TagsRepository repository) {
		this.repository = repository;
	}

	@Override
	@Caching(evict = {
		@CacheEvict(value = "tags", allEntries = true),
		@CacheEvict(value = "popularTags", allEntries = true)
	})
	public List<TagResponse> resolveTags(List<String> names) {

		// Step 1 — clean the names
		Set<String> normalized = normalize(names);
		if (normalized.isEmpty())
			return List.of();

		// Step 2 — find tags that already exist in DB
		Map<String, Tag> existingMap = repository.findByTagNameIn(normalized).stream()
				.collect(Collectors.toMap(Tag::getTagName, Function.identity()));

		// Step 3 — batch-create only the ones that don't exist
		List<Tag> missingTags = normalized.stream()
				.filter(name -> !existingMap.containsKey(name))
				.map(Tag::new)
				.toList();
		if (!missingTags.isEmpty()) {
			repository.saveAll(missingTags).forEach(tag -> existingMap.put(tag.getTagName(), tag));
		}

		// Step 4 — return all tags
		return normalized.stream().map(existingMap::get).map(tag -> new TagResponse(tag.getTagId(), tag.getTagName()))
				.toList();
	}

	@Cacheable(value = "popularTags", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
	@Transactional(readOnly = true)
	@Override
	public Page<Tag> findAllPopularTags(Pageable pageable) {
		return repository.findPopularTags(pageable);
	}

	@Caching(evict = {
		@CacheEvict(value = "tags", allEntries = true),
		@CacheEvict(value = "popularTags", allEntries = true)
	})
	@Override
	public void deleteTag(Long id) {
		Tag tags = repository.findById(id).orElseThrow(() -> new TagNotFoundException("Tag not found"));
		repository.delete(tags);
	}

	@Cacheable(value = "tags", key = "'all'")
	@Transactional(readOnly = true)
	@Override
	public List<Tag> findAll() {
		List<Tag> allTags = repository.findAll();
		if (allTags.isEmpty()) {
			throw new TagNotFoundException("No tages found");
		}
		return allTags;
	}

	private Set<String> normalize(List<String> names) {
		if (names == null)
			return Set.of();
		return names.stream().filter(Objects::nonNull).map(s -> s.trim().toLowerCase()).filter(s -> !s.isBlank())
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}
}
