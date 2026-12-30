package com.example.demo.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.CategoryDto;
import com.example.demo.entity.Category;
import com.example.demo.exception.CategoryNotFoundException;
import com.example.demo.exception.SlugAlreadyExistException;
import com.example.demo.repository.CategoryRepository;

@Service
public class CategoryServiceImpl implements CategoryService {

	private final CategoryRepository categoryRepository;

	public CategoryServiceImpl(CategoryRepository categoryRepository) {
		this.categoryRepository = categoryRepository;
	}
	
	@Override
	@Transactional
	@CacheEvict(value = "allCategories", allEntries = true)
	public Category createCategory(CategoryDto dto) {
		if (categoryRepository.findByCategorySlug(dto.getCategorySlug()).isPresent()) {
			throw new SlugAlreadyExistException("Slug already exists");
		}
		Category category = new Category();
		category.setCategoryName(dto.getCategoryName());
		category.setCategorySlug(dto.getCategorySlug());
		category.setDescription(dto.getDescription());

		if (dto.getParentId() != null) {
			Category parentCategory = categoryRepository.findById(dto.getParentId())
					.orElseThrow(() -> new CategoryNotFoundException("Parent category not found"));
			category.setParent(parentCategory);
		} else {
			category.setParent(null);
		}

		return categoryRepository.save(category);
	}

	@Caching(evict = {
			@CacheEvict(value = "category", key = "#cId"),
			@CacheEvict(value = "allCategories", allEntries = true)
	})
	@Override
	@Transactional
	public Category updateCategories(Long cId, CategoryDto category) {
		Category existedCategory = categoryRepository.findById(cId)
				.orElseThrow(() -> new CategoryNotFoundException("Category not found exception"));
		
		if (category.getParentId() != null) {
			Category parentCategory = categoryRepository.findById(category.getParentId())
					.orElseThrow(() -> new CategoryNotFoundException("Parent category not found"));
			existedCategory.setParent(parentCategory);
		} else {
			existedCategory.setParent(null);
		}
		existedCategory.setCategoryName(category.getCategoryName());
		existedCategory.setCategorySlug(category.getCategorySlug());
		existedCategory.setDescription(category.getDescription());
		return categoryRepository.save(existedCategory);

	}

	@Override
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = "category", key = "#cId"),
			@CacheEvict(value = "allCategories", allEntries = true)
	})
	public void deleteCatory(Long cId) {
		Category category = categoryRepository.findById(cId)
				.orElseThrow(() -> new CategoryNotFoundException("Category not Found"));
		categoryRepository.delete(category);
	}

	@Cacheable(value = "category", key = "#cId")
	@Override
	@Transactional(readOnly = true)
	public String isExistCatgory(Long cId) {
		boolean existsById = categoryRepository.existsById(cId);
		return existsById ? "valid Category " : "not valid category";
	}

	@Override
	@Cacheable(value = "allCategories", key = "#page + '-' + #sortBy")
	@Transactional(readOnly = true)
	public Page<Category> getAllCategories(int page, String sortBy) {
		Pageable pageable = PageRequest.of(Math.max(page, 0), 10, Sort.by(sortBy).ascending());
		return categoryRepository.findAll(pageable);
	}
}
