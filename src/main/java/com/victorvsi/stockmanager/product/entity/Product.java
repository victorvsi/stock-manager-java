package com.victorvsi.stockmanager.product.entity;

import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.quantity.Quantities;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Unit unit;

    // Changed only by stock movements, never through the product API.
    @Column(nullable = false, precision = 12, scale = Quantities.SCALE)
    private BigDecimal currentStock;

    @Column(nullable = false, precision = 12, scale = Quantities.SCALE)
    private BigDecimal minimumStock;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private boolean active;

    // Updates write every column, current_stock included: stale writes must fail, not overwrite.
    @Version
    @Column(nullable = false)
    private long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Product() {}

    public Product(
            String name, String description, String sku, Unit unit, BigDecimal minimumStock, Category category) {
        this.name = name;
        this.description = description;
        this.sku = sku;
        this.unit = unit;
        this.minimumStock = Quantities.normalize(minimumStock);
        this.category = category;
        this.currentStock = Quantities.ZERO;
        this.active = true;
    }

    public void update(
            String name, String description, String sku, Unit unit, BigDecimal minimumStock, Category category) {
        this.name = name;
        this.description = description;
        this.sku = sku;
        this.unit = unit;
        this.minimumStock = Quantities.normalize(minimumStock);
        this.category = category;
    }

    public void changeStatus(boolean active) {
        this.active = active;
    }

    public void addStock(BigDecimal quantity) {
        requireMovable(quantity);
        BigDecimal updated = currentStock.add(Quantities.normalize(quantity));
        if (updated.compareTo(new BigDecimal(Quantities.MAX_VALUE)) > 0) {
            throw new BusinessRuleException("Stock cannot exceed " + Quantities.MAX_VALUE);
        }
        this.currentStock = updated;
    }

    public void removeStock(BigDecimal quantity) {
        requireMovable(quantity);
        BigDecimal requested = Quantities.normalize(quantity);
        if (requested.compareTo(currentStock) > 0) {
            throw new BusinessRuleException(
                    "Insufficient stock: available " + currentStock + ", requested " + requested);
        }
        this.currentStock = currentStock.subtract(requested);
    }

    private void requireMovable(BigDecimal quantity) {
        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (!active) {
            throw new BusinessRuleException("Product is inactive: " + sku);
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getSku() {
        return sku;
    }

    public Unit getUnit() {
        return unit;
    }

    public BigDecimal getCurrentStock() {
        return currentStock;
    }

    public BigDecimal getMinimumStock() {
        return minimumStock;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
