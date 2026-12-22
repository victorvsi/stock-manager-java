package com.victorvsi.stockmanager.movement.entity;

import com.victorvsi.stockmanager.common.quantity.Quantities;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.supplier.entity.Supplier;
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
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Immutable
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MovementType type;

    @Column(nullable = false, precision = 12, scale = Quantities.SCALE)
    private BigDecimal quantity;

    @Column(nullable = false, length = 255)
    private String reason;

    @CreationTimestamp
    @Column(nullable = false)
    private Instant createdAt;

    protected StockMovement() {}

    private StockMovement(
            Product product, Supplier supplier, MovementType type, BigDecimal quantity, String reason) {
        this.product = product;
        this.supplier = supplier;
        this.type = type;
        this.quantity = Quantities.normalize(quantity);
        this.reason = reason;
    }

    /** {@code supplier} may be {@code null}. */
    public static StockMovement entry(Product product, Supplier supplier, BigDecimal quantity, String reason) {
        return new StockMovement(product, supplier, MovementType.ENTRY, quantity, reason);
    }

    public static StockMovement exit(Product product, BigDecimal quantity, String reason) {
        return new StockMovement(product, null, MovementType.EXIT, quantity, reason);
    }

    public UUID getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public MovementType getType() {
        return type;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
