package com.victorvsi.stockmanager.report.repository;

import com.victorvsi.stockmanager.movement.entity.MovementType;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.report.dto.LowStockItem;
import com.victorvsi.stockmanager.report.dto.ProductBalance;
import com.victorvsi.stockmanager.report.dto.ProductMovementTotals;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends Repository<Product, UUID> {

    @Query("select count(p) from Product p where p.active = true")
    long countActiveProducts();

    @Query("select count(p) from Product p where p.active = true and p.currentStock <= p.minimumStock")
    long countLowStockProducts();

    @Query("""
            select count(m) from StockMovement m
            where m.type = :type and m.createdAt >= :start and m.createdAt < :end
            """)
    long countMovements(
            @Param("type") MovementType type, @Param("start") Instant start, @Param("end") Instant end);

    @Query("""
            select new com.victorvsi.stockmanager.report.dto.ProductBalance(
                p.id, p.name, p.sku, p.unit, p.currentStock)
            from Product p
            where p.active = true
            order by p.currentStock, p.name, p.id
            """)
    List<ProductBalance> findLowestStock(Limit limit);

    @Query(
            value = """
                    select new com.victorvsi.stockmanager.report.dto.LowStockItem(
                        p.id, p.name, p.sku, p.unit, p.currentStock, p.minimumStock,
                        p.minimumStock - p.currentStock)
                    from Product p
                    where p.active = true and p.currentStock <= p.minimumStock
                    order by p.minimumStock - p.currentStock desc, p.name, p.id
                    """,
            countQuery = "select count(p) from Product p where p.active = true and p.currentStock <= p.minimumStock")
    Page<LowStockItem> findLowStock(Pageable pageable);

    @Query(
            value = """
                    select new com.victorvsi.stockmanager.report.dto.ProductMovementTotals(
                        p.id, p.name, p.sku, p.unit,
                        sum(case when m.type = ENTRY then 1L else 0L end),
                        sum(case when m.type = ENTRY then m.quantity else 0bd end),
                        sum(case when m.type = EXIT then 1L else 0L end),
                        sum(case when m.type = EXIT then m.quantity else 0bd end))
                    from StockMovement m join m.product p
                    where m.createdAt >= :start and m.createdAt < :end
                    group by p.id, p.name, p.sku, p.unit
                    order by p.name, p.id
                    """,
            countQuery = """
                    select count(distinct m.product.id) from StockMovement m
                    where m.createdAt >= :start and m.createdAt < :end
                    """)
    Page<ProductMovementTotals> findMovementTotals(
            @Param("start") Instant start, @Param("end") Instant end, Pageable pageable);
}
