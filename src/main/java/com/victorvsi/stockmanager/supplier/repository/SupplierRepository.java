package com.victorvsi.stockmanager.supplier.repository;

import com.victorvsi.stockmanager.supplier.entity.Supplier;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    List<Supplier> findAllByOrderByNameAsc();

    boolean existsByDocument(String document);

    boolean existsByDocumentAndIdNot(String document, UUID id);

    // Shared lock: blocks status changes until commit without serializing entries of the same supplier.
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select s from Supplier s where s.id = :id")
    Optional<Supplier> findByIdForShare(@Param("id") UUID id);
}
