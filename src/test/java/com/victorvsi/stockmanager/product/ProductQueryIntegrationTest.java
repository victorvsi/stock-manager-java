package com.victorvsi.stockmanager.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.victorvsi.stockmanager.AbstractIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class ProductQueryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private String foodId;

    @BeforeEach
    void setUpCategory() throws Exception {
        foodId = createCategory("Food");
    }

    @Test
    void emptyListUsesDefaultPage() throws Exception {
        list("").andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void productsWithEqualNamesAreOrderedByIdAcrossPages() throws Exception {
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            expected.add(insertProduct(foodId, "Rice", "RICE-" + i, "0", "0", true));
        }
        Collections.sort(expected);

        List<String> ids = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            String body = list("?size=2&page=" + page)
                    .andExpect(jsonPath("$.totalItems").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            ids.addAll(JsonPath.read(body, "$.items[*].id"));
        }

        assertThat(ids).isEqualTo(expected);
    }

    @Test
    void filtersWorkTogether() throws Exception {
        String drinksId = createCategory("Drinks");
        insertProduct(foodId, "Brown rice", "A1", "0", "0", true);
        insertProduct(foodId, "White rice", "A2", "0", "0", false);
        insertProduct(foodId, "Beans", "RICE-LIKE", "0", "0", true);
        insertProduct(drinksId, "Rice milk", "D1", "0", "0", true);

        list("?search=RiCe").andExpect(jsonPath("$.totalItems").value(4));
        list("?search=rice&active=true&categoryId=" + foodId)
                .andExpect(jsonPath("$.items[*].sku").value(contains("RICE-LIKE", "A1")));
    }

    @Test
    void searchTreatsWildcardsAsText() throws Exception {
        insertProduct(foodId, "Juice 100%", "J1", "0", "0", true);
        insertProduct(foodId, "Juice 100 ml", "J2", "0", "0", true);
        insertProduct(foodId, "Soda", "S_1", "0", "0", true);

        mockMvc.perform(get("/api/v1/products").param("search", "100%"))
                .andExpect(jsonPath("$.items[*].sku").value(contains("J1")));
        list("?search=_").andExpect(jsonPath("$.items[*].sku").value(contains("S_1")));
    }

    @Test
    void sortsByStock() throws Exception {
        insertProduct(foodId, "A", "A", "5", "0", true);
        insertProduct(foodId, "B", "B", "10", "0", true);
        insertProduct(foodId, "C", "C", "1", "0", true);

        list("?sort=STOCK").andExpect(jsonPath("$.items[*].sku").value(contains("C", "A", "B")));
        list("?sort=STOCK&direction=DESC").andExpect(jsonPath("$.items[*].sku").value(contains("B", "A", "C")));
    }

    @Test
    void lowStockIncludesTheMinimumAndIgnoresInactiveProducts() throws Exception {
        insertProduct(foodId, "Above", "ABOVE", "5.001", "5", true);
        insertProduct(foodId, "Equal", "EQUAL", "5", "5", true);
        insertProduct(foodId, "Below", "BELOW", "1", "5", true);
        insertProduct(foodId, "Inactive", "INACTIVE", "0", "5", false);

        mockMvc.perform(get("/api/v1/products/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[*].sku").value(contains("BELOW", "EQUAL")));
    }

    @Test
    void lowStockLoadsProductsAndCategoriesInOneQuery() throws Exception {
        insertProduct(foodId, "Rice", "RICE", "0", "1", true);
        insertProduct(createCategory("Drinks"), "Cola", "COLA", "0", "1", true);
        Statistics statistics =
                entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        mockMvc.perform(get("/api/v1/products/low-stock"))
                .andExpect(jsonPath("$.totalItems").value(2));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
        "page, -1",
        "page, 1000001",
        "page, abc",
        "size, 0",
        "size, 101",
        "size, 99999999999",
        "sort, PRICE",
        "direction, UP",
        "active, maybe",
        "categoryId, 123"
    })
    void rejectsInvalidParameters(String parameter, String value) throws Exception {
        mockMvc.perform(get("/api/v1/products").param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(parameter))
                .andExpect(jsonPath("$.errors[0].message").value(not(containsString("java"))));
    }

    @Test
    void rejectsNulCharacterInSearch() throws Exception {
        mockMvc.perform(get("/api/v1/products").param("search", "a\0b")).andExpect(status().isBadRequest());
    }

    private ResultActions list(String query) throws Exception {
        return mockMvc.perform(get("/api/v1/products" + query)).andExpect(status().isOk());
    }
}
