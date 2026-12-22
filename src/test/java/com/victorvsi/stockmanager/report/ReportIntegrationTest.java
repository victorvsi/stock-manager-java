package com.victorvsi.stockmanager.report;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

class ReportIntegrationTest extends AbstractIntegrationTest {

    private String categoryId;

    @BeforeEach
    void setUpCategory() throws Exception {
        categoryId = createCategory("Food");
    }

    @Test
    void summaryOfEmptyStockIsZero() throws Exception {
        report("summary")
                .andExpect(jsonPath("$.activeProducts").value(0))
                .andExpect(jsonPath("$.lowStockProducts").value(0))
                .andExpect(jsonPath("$.movements.total").value(0))
                .andExpect(jsonPath("$.lowestStockProducts.length()").value(0));
    }

    @Test
    void summaryCountsActiveAndLowStockProductsAndMovementsInPeriod() throws Exception {
        String riceId = insertProduct(categoryId, "Rice", "RICE", "3", "5", true);
        insertProduct(categoryId, "Beans", "BEANS", "9", "1", true);
        insertProduct(categoryId, "Old", "OLD", "0", "5", false);
        insertMovement(riceId, null, "ENTRY", "5", "2026-11-30T00:00:00Z");
        insertMovement(riceId, null, "ENTRY", "5", "2026-12-01T00:00:00Z");
        insertMovement(riceId, null, "EXIT", "2", "2026-12-02T00:00:00Z");
        insertMovement(riceId, null, "EXIT", "5", "2027-01-01T00:00:00Z");

        report("summary?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z")
                .andExpect(jsonPath("$.activeProducts").value(2))
                .andExpect(jsonPath("$.lowStockProducts").value(1))
                .andExpect(jsonPath("$.movements.total").value(2))
                .andExpect(jsonPath("$.movements.entries").value(1))
                .andExpect(jsonPath("$.movements.exits").value(1))
                .andExpect(jsonPath("$.lowestStockProducts[*].sku").value(contains("RICE", "BEANS")));
        report("summary").andExpect(jsonPath("$.movements.total").value(4));
    }

    @Test
    void summaryListsAtMostFiveProducts() throws Exception {
        for (int i = 0; i < 7; i++) {
            insertProduct(categoryId, "P" + i, "P" + i, String.valueOf(10 - i), "0", true);
        }

        report("summary")
                .andExpect(jsonPath("$.lowestStockProducts[*].sku").value(contains("P6", "P5", "P4", "P3", "P2")));
    }

    @Test
    void lowStockListsLargestShortageFirst() throws Exception {
        insertProduct(categoryId, "Equal", "EQUAL", "5", "5", true);
        insertProduct(categoryId, "Short", "SHORT", "2", "4", true);
        insertProduct(categoryId, "Shortest", "SHORTEST", "3", "10.5", true);
        insertProduct(categoryId, "Fine", "FINE", "6", "5", true);

        report("low-stock")
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items[*].sku").value(contains("SHORTEST", "SHORT", "EQUAL")))
                .andExpect(jsonPath("$.items[*].shortage").value(contains(7.5, 2.0, 0.0)));
    }

    @Test
    void movementTotalsAreGroupedByProduct() throws Exception {
        String riceId = insertProduct(categoryId, "Rice", "RICE", "0", "0", true);
        String beansId = insertProduct(categoryId, "Beans", "BEANS", "0", "0", true);
        insertProduct(categoryId, "Idle", "IDLE", "0", "0", true);
        insertMovement(riceId, null, "ENTRY", "10.5", "2026-12-01T00:00:00Z");
        insertMovement(riceId, null, "ENTRY", "0.25", "2026-12-02T00:00:00Z");
        insertMovement(riceId, null, "EXIT", "3", "2026-12-03T00:00:00Z");
        insertMovement(riceId, null, "EXIT", "7", "2027-01-01T00:00:00Z");
        insertMovement(beansId, null, "ENTRY", "4", "2026-12-04T00:00:00Z");

        report("movements?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z")
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[*].sku").value(contains("BEANS", "RICE")))
                .andExpect(jsonPath("$.items[0].exitQuantity").value(0.0))
                .andExpect(jsonPath("$.items[1].entryCount").value(2))
                .andExpect(jsonPath("$.items[1].exitCount").value(1))
                .andExpect(jsonPath("$.items[1].entryQuantity").value(10.75))
                .andExpect(jsonPath("$.items[1].exitQuantity").value(3.0));
        report("movements?size=1&page=1")
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].sku").value("RICE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"summary", "movements"})
    void rejectsInvertedPeriod(String report) throws Exception {
        mockMvc.perform(get("/api/v1/reports/" + report)
                        .param("from", "2027-01-01T00:00:00Z")
                        .param("to", "2026-12-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("to"));
    }

    private ResultActions report(String path) throws Exception {
        return mockMvc.perform(get("/api/v1/reports/" + path)).andExpect(status().isOk());
    }
}
