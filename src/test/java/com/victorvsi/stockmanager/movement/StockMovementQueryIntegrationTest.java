package com.victorvsi.stockmanager.movement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.victorvsi.stockmanager.AbstractIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;

class StockMovementQueryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private String riceId;
    private String supplierId;
    private String first;
    private String second;
    private String third;
    private String fourth;

    @BeforeEach
    void setUpMovements() throws Exception {
        String categoryId = createCategory("Food");
        riceId = insertProduct(categoryId, "Rice", "RICE", "0", "0", true);
        String beansId = insertProduct(categoryId, "Beans", "BEANS", "0", "0", true);
        supplierId = JsonPath.read(
                postJson("/api/v1/suppliers", "{\"name\": \"Acme\"}")
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id");
        first = insertMovement(riceId, supplierId, "ENTRY", "10", "2026-11-30T23:30:00-03:00");
        second = insertMovement(riceId, null, "ENTRY", "5", "2026-12-01T00:00:00-03:00");
        third = insertMovement(riceId, null, "EXIT", "2", "2026-12-10T12:00:00-03:00");
        fourth = insertMovement(beansId, supplierId, "ENTRY", "7", "2027-01-01T00:00:00-03:00");
    }

    @Test
    void listsNewestFirstByDefault() throws Exception {
        list("/movements")
                .andExpect(ids(fourth, third, second, first))
                .andExpect(jsonPath("$.totalItems").value(4))
                .andExpect(jsonPath("$.items[0].product.sku").value("BEANS"))
                .andExpect(jsonPath("$.items[0].supplier.name").value("Acme"));
        list("/movements?direction=ASC&size=2&page=1").andExpect(ids(third, fourth));
    }

    @Test
    void periodIncludesStartExcludesEndAndRespectsOffset() throws Exception {
        list("/movements?from=2026-12-01T00:00:00-03:00&to=2027-01-01T00:00:00-03:00")
                .andExpect(ids(third, second));
        list("/movements?from=2026-12-01T00:00:00Z&to=2027-01-01T00:00:00Z").andExpect(ids(third, second, first));
        list("/movements?from=2026-12-10T15:00:00Z").andExpect(ids(fourth, third));
        list("/movements?to=2026-12-01T03:00:00Z").andExpect(ids(first));
    }

    @Test
    void filtersWorkTogether() throws Exception {
        list("/movements?type=ENTRY&productId=" + riceId).andExpect(ids(second, first));
        list("/movements?type=ENTRY&productId=" + riceId + "&supplierId=" + supplierId
                        + "&from=2026-11-01T00:00:00Z&to=2026-12-01T03:00:00Z")
                .andExpect(ids(first));
        list("/movements?type=EXIT&supplierId=" + supplierId)
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void productHistoryContainsOnlyItsMovements() throws Exception {
        list("/products/" + riceId + "/movements").andExpect(ids(third, second, first));
        list("/products/" + riceId + "/movements?type=EXIT").andExpect(ids(third));
        mockMvc.perform(get("/api/v1/products/{id}/movements", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void movementsInTheSameInstantAreOrderedByIdAcrossPages() throws Exception {
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            expected.add(insertMovement(riceId, null, "EXIT", "1", "2028-01-01T00:00:00Z"));
        }
        expected.sort(Comparator.reverseOrder());

        List<String> ids = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            String body = list("/movements?from=2028-01-01T00:00:00Z&size=2&page=" + page)
                    .andReturn()
                    .getResponse()
                    .getContentAsString();
            ids.addAll(JsonPath.read(body, "$.items[*].id"));
        }

        assertThat(ids).isEqualTo(expected);
    }

    @Test
    void listLoadsMovementsWithProductAndSupplierInOneQuery() throws Exception {
        Statistics statistics =
                entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        list("/movements");

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"from, 2026-12-01", "to, 2026-12-01T00:00:00", "type, OTHER", "supplierId, 1", "productId, 1"})
    void rejectsInvalidFilters(String parameter, String value) throws Exception {
        mockMvc.perform(get("/api/v1/movements").param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(parameter))
                .andExpect(jsonPath("$.errors[0].message").value("has an invalid value"));
    }

    @Test
    void rejectsPeriodThatDoesNotEndAfterItsStart() throws Exception {
        mockMvc.perform(get("/api/v1/movements?from=2026-12-01T00:00:00Z&to=2026-12-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("to")));
    }

    @Test
    void acceptsPeriodBeyondTheDatabaseRange() throws Exception {
        list("/movements?from=-999999999-01-01T00:00:00Z&to=%2B999999999-01-01T00:00:00Z")
                .andExpect(jsonPath("$.totalItems").value(4));
    }

    private ResultActions list(String path) throws Exception {
        return mockMvc.perform(get(URI.create("/api/v1" + path))).andExpect(status().isOk());
    }

    private static ResultMatcher ids(String... ids) {
        return jsonPath("$.items[*].id").value(contains(ids));
    }
}
