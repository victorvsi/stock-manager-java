package com.victorvsi.stockmanager.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.category.repository.CategoryRepository;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.product.dto.ProductRequest;
import com.victorvsi.stockmanager.product.dto.ProductResponse;
import com.victorvsi.stockmanager.product.dto.ProductStatusRequest;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.entity.Unit;
import com.victorvsi.stockmanager.product.repository.ProductRepository;
import com.victorvsi.stockmanager.product.service.ProductService;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final UUID CATEGORY_ID = UUID.randomUUID();

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private ProductService productService;
    private Category category;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, categoryRepository);
        category = new Category("Beverages", null);
    }

    @Test
    void createStartsWithZeroStockAndNormalizesSku() {
        given(productRepository.existsBySku("COLA-350")).willReturn(false);
        given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.of(category));
        given(productRepository.saveAndFlush(any(Product.class))).willAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(request(" cola-350 ", "5"));

        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getSku()).isEqualTo("COLA-350");
        assertThat(saved.getValue().getCurrentStock()).isEqualByComparingTo("0");
        assertThat(saved.getValue().getCurrentStock().scale()).isEqualTo(3);
        assertThat(saved.getValue().getMinimumStock()).isEqualTo(new BigDecimal("5.000"));
        assertThat(saved.getValue().isActive()).isTrue();
        assertThat(response.category().name()).isEqualTo("Beverages");
    }

    @Test
    void createRejectsDuplicateSku() {
        given(productRepository.existsBySku("COLA-350")).willReturn(true);

        assertThatThrownBy(() -> productService.create(request("cola-350", "5")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("COLA-350");
        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void createRejectsMissingCategory() {
        given(productRepository.existsBySku("COLA-350")).willReturn(false);
        given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(request("COLA-350", "5")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    @Test
    void updateRejectsSkuUsedByAnotherProduct() {
        UUID id = UUID.randomUUID();
        given(productRepository.findById(id)).willReturn(Optional.of(product()));
        given(productRepository.existsBySkuAndIdNot("WATER-500", id)).willReturn(true);

        assertThatThrownBy(() -> productService.update(id, request("water-500", "5")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateChangesFieldsAndKeepsStock() {
        UUID id = UUID.randomUUID();
        Product product = product();
        Category snacks = new Category("Snacks", null);
        UUID snacksId = UUID.randomUUID();
        given(productRepository.findById(id)).willReturn(Optional.of(product));
        given(productRepository.existsBySkuAndIdNot("CHIPS-100", id)).willReturn(false);
        given(categoryRepository.findById(snacksId)).willReturn(Optional.of(snacks));
        given(productRepository.saveAndFlush(product)).willReturn(product);

        ProductResponse response = productService.update(
                id, new ProductRequest("Chips", null, "chips-100", Unit.PCT, new BigDecimal("2.5"), snacksId));

        assertThat(response.sku()).isEqualTo("CHIPS-100");
        assertThat(response.unit()).isEqualTo(Unit.PCT);
        assertThat(response.minimumStock()).isEqualTo(new BigDecimal("2.500"));
        assertThat(response.category().name()).isEqualTo("Snacks");
        assertThat(response.currentStock()).isEqualByComparingTo("0");
    }

    @Test
    void updateStatusDeactivatesProduct() {
        UUID id = UUID.randomUUID();
        Product product = product();
        given(productRepository.findById(id)).willReturn(Optional.of(product));
        given(productRepository.saveAndFlush(product)).willReturn(product);

        ProductResponse response = productService.updateStatus(id, new ProductStatusRequest(false));

        assertThat(response.active()).isFalse();
    }

    @Test
    void deleteRemovesProduct() {
        UUID id = UUID.randomUUID();
        Product product = product();
        given(productRepository.findById(id)).willReturn(Optional.of(product));

        productService.delete(id);

        verify(productRepository).delete(product);
    }

    @Test
    void deleteRejectsProductWithMovements() {
        UUID id = UUID.randomUUID();
        given(productRepository.findById(id)).willReturn(Optional.of(product()));
        given(productRepository.hasMovements(id)).willReturn(true);

        assertThatThrownBy(() -> productService.delete(id))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("movements");
        verify(productRepository, never()).delete(any());
    }

    @Test
    void updateRejectsUnitChangeWhenProductHasMovements() {
        UUID id = UUID.randomUUID();
        given(productRepository.findById(id)).willReturn(Optional.of(product()));
        given(productRepository.hasMovements(id)).willReturn(true);

        assertThatThrownBy(() -> productService.update(
                        id, new ProductRequest("Cola", null, "COLA-350", Unit.L, BigDecimal.ONE, CATEGORY_ID)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Unit");
    }

    @Test
    void deleteThrowsWhenProductDoesNotExist() {
        UUID id = UUID.randomUUID();
        given(productRepository.findById(id)).willReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    private ProductRequest request(String sku, String minimumStock) {
        return new ProductRequest("Cola 350 ml", null, sku, Unit.UN, new BigDecimal(minimumStock), CATEGORY_ID);
    }

    private Product product() {
        return new Product("Cola 350 ml", null, "COLA-350", Unit.UN, new BigDecimal("5"), category);
    }
}
