package com.victorvsi.stockmanager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    // Not @Transactional: rolled-back tests would never flush, hiding constraint violations.
    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE stock_movements, products, categories, suppliers");
    }

    protected ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(
                post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected String insertProduct(
            String categoryId, String name, String sku, String currentStock, String minimumStock, boolean active) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO products (id, name, sku, unit, current_stock, minimum_stock, category_id, active,"
                        + " created_at, updated_at) VALUES (gen_random_uuid(), ?, ?, 'UN', ?::numeric, ?::numeric,"
                        + " ?::uuid, ?, now(), now()) RETURNING id::text",
                String.class,
                name,
                sku,
                currentStock,
                minimumStock,
                categoryId,
                active);
    }

    protected String insertMovement(
            String productId, String supplierId, String type, String quantity, String createdAt) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO stock_movements (id, product_id, supplier_id, type, quantity, reason, created_at)"
                        + " VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?, ?::numeric, 'Test', ?::timestamptz)"
                        + " RETURNING id::text",
                String.class,
                productId,
                supplierId,
                type,
                quantity,
                createdAt);
    }

    protected String createCategory(String name) throws Exception {
        String body = postJson("/api/v1/categories", """
                        {"name": "%s"}
                        """.formatted(name))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
