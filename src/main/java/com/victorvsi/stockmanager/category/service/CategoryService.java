package com.victorvsi.stockmanager.category.service;

import com.victorvsi.stockmanager.category.dto.CategoryRequest;
import com.victorvsi.stockmanager.category.dto.CategoryResponse;
import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.category.repository.CategoryRepository;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.text.TextNormalizer;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = TextNormalizer.required(request.name());
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw duplicateName(name);
        }
        Category category = new Category(name, TextNormalizer.optional(request.description()));
        return CategoryResponse.from(categoryRepository.saveAndFlush(category));
    }

    public PageResponse<CategoryResponse> findAll(PageQuery page) {
        return PageResponse.from(
                categoryRepository.findAll(page.sortedBy(Sort.Direction.ASC, "name")), CategoryResponse::from);
    }

    public CategoryResponse findById(UUID id) {
        return CategoryResponse.from(getCategory(id));
    }

    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest request) {
        Category category = getCategory(id);
        String name = TextNormalizer.required(request.name());
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName(name);
        }
        category.update(name, TextNormalizer.optional(request.description()));
        return CategoryResponse.from(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void delete(UUID id) {
        Category category = getCategory(id);
        if (categoryRepository.hasProducts(id)) {
            throw new BusinessRuleException("Category has products and cannot be deleted");
        }
        categoryRepository.delete(category);
    }

    private Category getCategory(UUID id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private static BusinessRuleException duplicateName(String name) {
        return new BusinessRuleException("Category name already in use: " + name);
    }
}
