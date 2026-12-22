package com.victorvsi.stockmanager.supplier.service;

import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.common.page.PageQuery;
import com.victorvsi.stockmanager.common.page.PageResponse;
import com.victorvsi.stockmanager.common.text.TextNormalizer;
import com.victorvsi.stockmanager.supplier.dto.SupplierRequest;
import com.victorvsi.stockmanager.supplier.dto.SupplierResponse;
import com.victorvsi.stockmanager.supplier.dto.SupplierStatusRequest;
import com.victorvsi.stockmanager.supplier.entity.Supplier;
import com.victorvsi.stockmanager.supplier.repository.SupplierRepository;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String document = normalizeDocument(request.document());
        if (document != null && supplierRepository.existsByDocument(document)) {
            throw duplicateDocument(document);
        }
        Supplier supplier = new Supplier(
                TextNormalizer.required(request.name()),
                document,
                request.email(),
                TextNormalizer.optional(request.phone()));
        return SupplierResponse.from(supplierRepository.saveAndFlush(supplier));
    }

    public PageResponse<SupplierResponse> findAll(PageQuery page) {
        return PageResponse.from(
                supplierRepository.findAll(page.sortedBy(Sort.Direction.ASC, "name")), SupplierResponse::from);
    }

    public SupplierResponse findById(UUID id) {
        return SupplierResponse.from(getSupplier(id));
    }

    @Transactional
    public SupplierResponse update(UUID id, SupplierRequest request) {
        Supplier supplier = getSupplier(id);
        String document = normalizeDocument(request.document());
        if (document != null && supplierRepository.existsByDocumentAndIdNot(document, id)) {
            throw duplicateDocument(document);
        }
        supplier.update(
                TextNormalizer.required(request.name()),
                document,
                request.email(),
                TextNormalizer.optional(request.phone()));
        return SupplierResponse.from(supplierRepository.saveAndFlush(supplier));
    }

    @Transactional
    public SupplierResponse updateStatus(UUID id, SupplierStatusRequest request) {
        Supplier supplier = getSupplier(id);
        supplier.changeStatus(request.active());
        return SupplierResponse.from(supplierRepository.saveAndFlush(supplier));
    }

    private Supplier getSupplier(UUID id) {
        return supplierRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
    }

    // Same document typed with or without punctuation must match the unique constraint.
    private static String normalizeDocument(String document) {
        if (document == null) {
            return null;
        }
        String normalized = document.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    private static BusinessRuleException duplicateDocument(String document) {
        return new BusinessRuleException("Document already in use: " + document);
    }
}
