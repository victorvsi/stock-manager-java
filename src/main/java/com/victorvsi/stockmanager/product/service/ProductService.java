package com.victorvsi.stockmanager.product.service;

import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.category.repository.CategoryRepository;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.text.TextNormalizer;
import com.victorvsi.stockmanager.product.dto.ProductFilter;
import com.victorvsi.stockmanager.product.dto.ProductRequest;
import com.victorvsi.stockmanager.product.dto.ProductResponse;
import com.victorvsi.stockmanager.product.dto.ProductStatusRequest;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.repository.ProductRepository;
import com.victorvsi.stockmanager.product.repository.ProductSpecifications;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = normalizeSku(request.sku());
        if (productRepository.existsBySku(sku)) {
            throw duplicateSku(sku);
        }
        Product product = new Product(
                TextNormalizer.required(request.name()),
                TextNormalizer.optional(request.description()),
                sku,
                request.unit(),
                request.minimumStock(),
                getCategory(request.categoryId()));
        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    public PageResponse<ProductResponse> findAll(ProductFilter filter, PageQuery page) {
        return PageResponse.from(
                productRepository.findAll(
                        ProductSpecifications.matching(filter),
                        page.sortedBy(filter.direction(), filter.sort().property())),
                ProductResponse::from);
    }

    public PageResponse<ProductResponse> findLowStock(PageQuery page) {
        return PageResponse.from(
                productRepository.findLowStock(page.sortedBy(Sort.Direction.ASC, "name")), ProductResponse::from);
    }

    public ProductResponse findById(UUID id) {
        return ProductResponse.from(getProduct(id));
    }

    @Transactional
    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = getProduct(id);
        String sku = normalizeSku(request.sku());
        if (productRepository.existsBySkuAndIdNot(sku, id)) {
            throw duplicateSku(sku);
        }
        if (product.getUnit() != request.unit() && productRepository.hasMovements(id)) {
            throw new BusinessRuleException("Unit cannot change after the product has stock movements");
        }
        product.update(
                TextNormalizer.required(request.name()),
                TextNormalizer.optional(request.description()),
                sku,
                request.unit(),
                request.minimumStock(),
                getCategory(request.categoryId()));
        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    @Transactional
    public ProductResponse updateStatus(UUID id, ProductStatusRequest request) {
        Product product = getProduct(id);
        product.changeStatus(request.active());
        return ProductResponse.from(productRepository.saveAndFlush(product));
    }

    @Transactional
    public void delete(UUID id) {
        Product product = getProduct(id);
        if (productRepository.hasMovements(id)) {
            throw new BusinessRuleException("Product has stock movements and cannot be deleted");
        }
        productRepository.delete(product);
    }

    private Product getProduct(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Category getCategory(UUID id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private static String normalizeSku(String sku) {
        return TextNormalizer.required(sku).toUpperCase(Locale.ROOT);
    }

    private static BusinessRuleException duplicateSku(String sku) {
        return new BusinessRuleException("SKU already in use: " + sku);
    }
}
