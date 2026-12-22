package com.victorvsi.stockmanager.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.victorvsi.stockmanager.AbstractIntegrationTest;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.repository.ProductRepository;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.ResultActions;

class ProductIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ProductRepository productRepository;

    private String categoryId;

    @BeforeEach
    void setUpCategory() throws Exception {
        categoryId = createCategory("Beverages");
    }

    @Test
    void createdProductStartsWithZeroStockAndNormalizedSku() throws Exception {
        String id = createProduct(" cola-350 ", "1.234");

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("COLA-350"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.category.id").value(categoryId));

        BigDecimal currentStock = jdbcTemplate.queryForObject(
                "SELECT current_stock FROM products WHERE id = ?::uuid", BigDecimal.class, id);
        BigDecimal minimumStock = jdbcTemplate.queryForObject(
                "SELECT minimum_stock FROM products WHERE id = ?::uuid", BigDecimal.class, id);
        assertThat(currentStock).isEqualTo(new BigDecimal("0.000"));
        assertThat(minimumStock).isEqualTo(new BigDecimal("1.234"));
    }

    @Test
    void rejectsDuplicateSkuIgnoringCase() throws Exception {
        createProduct("COLA-350", "0");

        postJson("/api/v1/products", body("cola-350", "0", categoryId)).andExpect(status().isConflict());
    }

    @Test
    void rejectsUnknownCategory() throws Exception {
        postJson("/api/v1/products", body("COLA-350", "0", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateChangesFieldsButNotStock() throws Exception {
        String id = createProduct("COLA-350", "5");
        jdbcTemplate.update("UPDATE products SET current_stock = 7 WHERE id = ?::uuid", id);

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Cola 2 L", "sku": "cola-2l", "unit": "L", "minimumStock": 2.5,
                                 "categoryId": "%s", "currentStock": 100}
                                """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cola 2 L"))
                .andExpect(jsonPath("$.sku").value("COLA-2L"))
                .andExpect(jsonPath("$.unit").value("L"))
                .andExpect(jsonPath("$.currentStock").value(7));
    }

    @Test
    void updateCanKeepTheSameSku() throws Exception {
        String id = createProduct("COLA-350", "5");

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("cola-350", "8", categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minimumStock").value(8));
    }

    @Test
    void staleProductWriteIsRejected() throws Exception {
        String id = createProduct("COLA-350", "0");
        Product stale = productRepository.findById(UUID.fromString(id)).orElseThrow();
        patchStatus(id, false).andExpect(status().isOk());

        stale.changeStatus(true);

        assertThatThrownBy(() -> productRepository.saveAndFlush(stale))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void databaseRejectsDuplicateSku() throws Exception {
        createProduct("COLA-350", "0");

        assertThatThrownBy(() -> jdbcTemplate.update(
                        "INSERT INTO products (id, name, sku, unit, minimum_stock, category_id, created_at, updated_at)"
                                + " VALUES (gen_random_uuid(), 'Other', 'COLA-350', 'UN', 0, ?::uuid, now(), now())",
                        categoryId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void productCanBeDeactivatedAndReactivated() throws Exception {
        String id = createProduct("COLA-350", "0");

        patchStatus(id, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(jsonPath("$.active").value(false));
        patchStatus(id, true).andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void listIncludesCategoryOfEachProduct() throws Exception {
        createProduct("WATER-500", "0");
        createProduct("COLA-350", "0");

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].category.name").value("Beverages"));
    }

    @Test
    void listLoadsProductsAndCategoriesInOneQuery() throws Exception {
        createProduct("WATER-500", "0");
        String snacksId = createCategory("Snacks");
        postJson("/api/v1/products", body("CHIPS-100", "0", snacksId)).andExpect(status().isCreated());
        Statistics statistics =
                entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk());

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void productWithoutHistoryCanBeDeleted() throws Exception {
        String id = createProduct("COLA-350", "0");

        mockMvc.perform(delete("/api/v1/products/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/products/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void databaseRejectsNegativeStock() throws Exception {
        String id = createProduct("COLA-350", "0");

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE products SET current_stock = -1 WHERE id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private String createProduct(String sku, String minimumStock) throws Exception {
        String response = postJson("/api/v1/products", body(sku, minimumStock, categoryId))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions patchStatus(String id, boolean active) throws Exception {
        return mockMvc.perform(patch("/api/v1/products/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": %s}".formatted(active)));
    }

    private static String body(String sku, String minimumStock, String categoryId) {
        return """
                {"name": "Cola 350 ml", "sku": "%s", "unit": "UN", "minimumStock": %s, "categoryId": "%s"}
                """.formatted(sku, minimumStock, categoryId);
    }
}
