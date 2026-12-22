package com.victorvsi.stockmanager.supplier.repository;

import com.victorvsi.stockmanager.supplier.entity.Supplier;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    List<Supplier> findAllByOrderByNameAsc();

    boolean existsByDocument(String document);

    boolean existsByDocumentAndIdNot(String document, UUID id);
}
