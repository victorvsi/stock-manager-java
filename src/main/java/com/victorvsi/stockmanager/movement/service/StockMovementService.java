package com.victorvsi.stockmanager.movement.service;

import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.text.TextNormalizer;
import com.victorvsi.stockmanager.common.time.PeriodQuery;
import com.victorvsi.stockmanager.movement.dto.StockEntryRequest;
import com.victorvsi.stockmanager.movement.dto.StockExitRequest;
import com.victorvsi.stockmanager.movement.dto.StockMovementFilter;
import com.victorvsi.stockmanager.movement.dto.StockMovementResponse;
import com.victorvsi.stockmanager.movement.entity.StockMovement;
import com.victorvsi.stockmanager.movement.repository.StockMovementRepository;
import com.victorvsi.stockmanager.movement.repository.StockMovementSpecifications;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.repository.ProductRepository;
import com.victorvsi.stockmanager.supplier.entity.Supplier;
import com.victorvsi.stockmanager.supplier.repository.SupplierRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;

    public StockMovementService(
            StockMovementRepository stockMovementRepository,
            ProductRepository productRepository,
            SupplierRepository supplierRepository) {
        this.stockMovementRepository = stockMovementRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public StockMovementResponse registerEntry(StockEntryRequest request) {
        Product product = lockProduct(request.productId());
        Supplier supplier = request.supplierId() == null ? null : lockActiveSupplier(request.supplierId());
        product.addStock(request.quantity());
        return save(StockMovement.entry(
                product, supplier, request.quantity(), TextNormalizer.required(request.reason())));
    }

    @Transactional
    public StockMovementResponse registerExit(StockExitRequest request) {
        Product product = lockProduct(request.productId());
        product.removeStock(request.quantity());
        return save(StockMovement.exit(product, request.quantity(), TextNormalizer.required(request.reason())));
    }

    public StockMovementResponse findById(UUID id) {
        return stockMovementRepository
                .findById(id)
                .map(StockMovementResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Stock movement", id));
    }

    /** {@code productId} may be {@code null} to include every product. */
    public PageResponse<StockMovementResponse> findAll(
            UUID productId, StockMovementFilter filter, PeriodQuery period, PageQuery page) {
        return PageResponse.from(
                stockMovementRepository.findAll(
                        StockMovementSpecifications.matching(productId, filter, period.toPeriod()),
                        page.sortedBy(filter.direction(), "createdAt")),
                StockMovementResponse::from);
    }

    public PageResponse<StockMovementResponse> findByProduct(
            UUID productId, StockMovementFilter filter, PeriodQuery period, PageQuery page) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", productId);
        }
        return findAll(productId, filter, period, page);
    }

    private StockMovementResponse save(StockMovement movement) {
        return StockMovementResponse.from(stockMovementRepository.saveAndFlush(movement));
    }

    private Product lockProduct(UUID id) {
        return productRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private Supplier lockActiveSupplier(UUID id) {
        Supplier supplier = supplierRepository
                .findByIdForShare(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
        if (!supplier.isActive()) {
            throw new BusinessRuleException("Supplier is inactive: " + id);
        }
        return supplier;
    }
}
