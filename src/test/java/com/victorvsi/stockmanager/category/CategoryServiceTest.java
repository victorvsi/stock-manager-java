package com.victorvsi.stockmanager.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.victorvsi.stockmanager.category.dto.CategoryRequest;
import com.victorvsi.stockmanager.category.dto.CategoryResponse;
import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.category.repository.CategoryRepository;
import com.victorvsi.stockmanager.category.service.CategoryService;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository);
    }

    @Test
    void createTrimsFieldsAndSavesCategory() {
        given(categoryRepository.existsByNameIgnoreCase("Beverages")).willReturn(false);
        given(categoryRepository.saveAndFlush(any(Category.class))).willAnswer(invocation -> invocation.getArgument(0));

        CategoryResponse response = categoryService.create(new CategoryRequest("  Beverages  ", "   "));

        ArgumentCaptor<Category> saved = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Beverages");
        assertThat(saved.getValue().getDescription()).isNull();
        assertThat(response.name()).isEqualTo("Beverages");
    }

    @Test
    void createRejectsNameAlreadyUsedIgnoringCase() {
        given(categoryRepository.existsByNameIgnoreCase("beverages")).willReturn(true);

        assertThatThrownBy(() -> categoryService.create(new CategoryRequest("beverages", null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("beverages");
        verify(categoryRepository, never()).saveAndFlush(any());
    }

    @Test
    void findByIdThrowsWhenCategoryDoesNotExist() {
        UUID id = UUID.randomUUID();
        given(categoryRepository.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.findById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void updateRejectsNameUsedByAnotherCategory() {
        UUID id = UUID.randomUUID();
        given(categoryRepository.findById(id)).willReturn(Optional.of(new Category("Snacks", null)));
        given(categoryRepository.existsByNameIgnoreCaseAndIdNot("Beverages", id))
                .willReturn(true);

        assertThatThrownBy(() -> categoryService.update(id, new CategoryRequest("Beverages", null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateChangesNameAndDescription() {
        UUID id = UUID.randomUUID();
        Category category = new Category("Snacks", null);
        given(categoryRepository.findById(id)).willReturn(Optional.of(category));
        given(categoryRepository.existsByNameIgnoreCaseAndIdNot("Salty snacks", id))
                .willReturn(false);
        given(categoryRepository.saveAndFlush(category)).willReturn(category);

        CategoryResponse response = categoryService.update(id, new CategoryRequest("Salty snacks", "Chips"));

        assertThat(response.name()).isEqualTo("Salty snacks");
        assertThat(response.description()).isEqualTo("Chips");
    }

    @Test
    void deleteRejectsCategoryWithProducts() {
        UUID id = UUID.randomUUID();
        Category category = new Category("Beverages", null);
        given(categoryRepository.findById(id)).willReturn(Optional.of(category));
        given(categoryRepository.hasProducts(id)).willReturn(true);

        assertThatThrownBy(() -> categoryService.delete(id))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("products");
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void deleteRemovesCategoryWithoutProducts() {
        UUID id = UUID.randomUUID();
        Category category = new Category("Beverages", null);
        given(categoryRepository.findById(id)).willReturn(Optional.of(category));
        given(categoryRepository.hasProducts(id)).willReturn(false);

        categoryService.delete(id);

        verify(categoryRepository).delete(category);
    }

    @Test
    void deleteThrowsWhenCategoryDoesNotExist() {
        UUID id = UUID.randomUUID();
        given(categoryRepository.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(id)).isInstanceOf(ResourceNotFoundException.class);
    }
}
