package com.victorvsi.stockmanager.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.victorvsi.stockmanager.category.entity.Category;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.entity.Unit;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductStockTest {

    private final Product product =
            new Product("Rice", null, "RICE", Unit.KG, BigDecimal.ZERO, new Category("Food", null));

    @Test
    void entriesIncreaseAndExitsDecreaseStockExactly() {
        product.addStock(new BigDecimal("0.1"));
        product.addStock(new BigDecimal("0.2"));
        product.removeStock(new BigDecimal("0.05"));

        assertThat(product.getCurrentStock()).isEqualTo(new BigDecimal("0.250"));
    }

    @Test
    void exitCanConsumeTheWholeStock() {
        product.addStock(new BigDecimal("5"));

        product.removeStock(new BigDecimal("5"));

        assertThat(product.getCurrentStock()).isEqualByComparingTo("0");
    }

    @Test
    void exitAboveStockIsRejectedAndKeepsBalance() {
        product.addStock(new BigDecimal("5"));

        assertThatThrownBy(() -> product.removeStock(new BigDecimal("5.001")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Insufficient stock: available 5.000, requested 5.001");
        assertThat(product.getCurrentStock()).isEqualByComparingTo("5");
    }

    @Test
    void entryAboveMaximumStockIsRejected() {
        product.addStock(new BigDecimal("999999999.999"));

        assertThatThrownBy(() -> product.addStock(new BigDecimal("0.001"))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void inactiveProductRejectsMovements() {
        product.addStock(BigDecimal.TEN);
        product.changeStatus(false);

        assertThatThrownBy(() -> product.addStock(BigDecimal.ONE)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> product.removeStock(BigDecimal.ONE)).isInstanceOf(BusinessRuleException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void nonPositiveQuantityIsRejected(String quantity) {
        BigDecimal value = new BigDecimal(quantity);

        assertThatThrownBy(() -> product.addStock(value)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> product.removeStock(value)).isInstanceOf(IllegalArgumentException.class);
    }
}
