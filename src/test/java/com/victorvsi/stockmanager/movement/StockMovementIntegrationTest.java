package com.victorvsi.stockmanager.movement;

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
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class StockMovementIntegrationTest extends AbstractIntegrationTest {

    private static final Duration LOCK_WAIT_LIMIT = Duration.ofSeconds(10);

    @Autowired
    private PlatformTransactionManager transactionManager;

    private String categoryId;
    private String productId;

    @BeforeEach
    void setUpProduct() throws Exception {
        categoryId = createCategory("Food");
        productId = idOf(postJson("/api/v1/products", productBody("KG")).andExpect(status().isCreated()));
    }

    @Test
    void entryIncreasesStockAndRecordsMovement() throws Exception {
        String supplierId = createSupplier();

        String id = idOf(entry("10.5", supplierId).andExpect(status().isCreated()));

        assertThat(currentStock()).isEqualTo(new BigDecimal("10.500"));
        mockMvc.perform(get("/api/v1/movements/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("ENTRY"))
                .andExpect(jsonPath("$.quantity").value(10.5))
                .andExpect(jsonPath("$.product.sku").value("RICE"))
                .andExpect(jsonPath("$.supplier.name").value("Acme"));
    }

    @Test
    void exitDecreasesStockAndRecordsMovement() throws Exception {
        entry("10", null).andExpect(status().isCreated());

        exit("4").andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("EXIT"));

        assertThat(currentStock()).isEqualByComparingTo("6");
        assertThat(movementCount()).isEqualTo(2);
    }

    @Test
    void exitAboveStockIsRejectedWithoutHistory() throws Exception {
        entry("5", null).andExpect(status().isCreated());

        exit("5.001").andExpect(status().isConflict());

        assertThat(currentStock()).isEqualByComparingTo("5");
        assertThat(movementCount()).isEqualTo(1);
    }

    @Test
    void unknownProductSupplierOrMovementReturnsNotFound() throws Exception {
        String unknown = UUID.randomUUID().toString();

        postJson("/api/v1/movements/entries", movementBody(unknown, "1", null)).andExpect(status().isNotFound());
        entry("1", unknown).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/movements/{id}", unknown)).andExpect(status().isNotFound());
        assertThat(movementCount()).isZero();
    }

    @Test
    void inactiveProductRejectsMovements() throws Exception {
        entry("5", null).andExpect(status().isCreated());
        deactivate("products", productId);

        entry("1", null).andExpect(status().isConflict());
        exit("1").andExpect(status().isConflict());

        assertThat(currentStock()).isEqualByComparingTo("5");
    }

    @Test
    void inactiveSupplierRejectsNewEntriesButKeepsHistory() throws Exception {
        String supplierId = createSupplier();
        String id = idOf(entry("5", supplierId).andExpect(status().isCreated()));
        deactivate("suppliers", supplierId);

        entry("1", supplierId).andExpect(status().isConflict());

        assertThat(currentStock()).isEqualByComparingTo("5");
        mockMvc.perform(get("/api/v1/movements/{id}", id)).andExpect(jsonPath("$.supplier.id").value(supplierId));
    }

    @Test
    void productWithMovementsKeepsUnitAndCannotBeDeleted() throws Exception {
        entry("5", null).andExpect(status().isCreated());

        updateProduct("L").andExpect(status().isConflict());
        updateProduct("KG").andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/products/{id}", productId)).andExpect(status().isConflict());

        assertThat(currentStock()).isEqualByComparingTo("5");
    }

    @Test
    void failureAtCommitRollsBackStockAndMovement() throws Exception {
        entry("10", null).andExpect(status().isCreated());
        jdbcTemplate.execute("""
                CREATE FUNCTION fail_movement() RETURNS trigger LANGUAGE plpgsql AS
                $$ BEGIN RAISE EXCEPTION 'forced failure' USING ERRCODE = 'check_violation'; END $$
                """);
        try {
            // Deferred: fires at commit, after the movement INSERT and the stock UPDATE have both run.
            jdbcTemplate.execute("""
                    CREATE CONSTRAINT TRIGGER fail_movement AFTER INSERT ON stock_movements
                    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION fail_movement()
                    """);

            exit("4").andExpect(status().isConflict());
        } finally {
            jdbcTemplate.execute("DROP FUNCTION fail_movement() CASCADE");
        }

        assertThat(currentStock()).isEqualByComparingTo("10");
        assertThat(movementCount()).isEqualTo(1);
    }

    @Test
    void onlyOneOfTwoSimultaneousExitsSucceedsWhenStockCoversOne() throws Exception {
        entry("10", null).andExpect(status().isCreated());

        List<MockHttpServletResponse> responses = simultaneousExits(2, "7");

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(201, 409);
        assertThat(responses)
                .filteredOn(response -> response.getStatus() == 409)
                .allSatisfy(response -> assertThat(response.getContentAsString()).contains("Insufficient stock"));
        assertThat(currentStock()).isEqualByComparingTo("3");
        assertThat(movementCount()).isEqualTo(2);
        assertThat(stockFromHistory()).isEqualByComparingTo(currentStock());
    }

    @Test
    void allSimultaneousExitsSucceedWhenStockCoversThem() throws Exception {
        entry("10", null).andExpect(status().isCreated());

        List<MockHttpServletResponse> responses = simultaneousExits(5, "2");

        assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsOnly(201);
        assertThat(currentStock()).isEqualByComparingTo("0");
        assertThat(stockFromHistory()).isEqualByComparingTo("0");
    }

    @Test
    void stockMatchesHistoryAfterSeveralMovements() throws Exception {
        entry("10.125", null).andExpect(status().isCreated());
        exit("0.1").andExpect(status().isCreated());
        exit("100").andExpect(status().isConflict());
        entry("0.2", null).andExpect(status().isCreated());
        exit("3.333").andExpect(status().isCreated());

        assertThat(currentStock()).isEqualTo(new BigDecimal("6.892"));
        assertThat(stockFromHistory()).isEqualTo(currentStock());
    }

    @Test
    void databaseRejectsInvalidMovements() {
        assertThatThrownBy(() -> insertMovement("ENTRY", 0)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertMovement("OTHER", 1)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PUT", "PATCH", "DELETE"})
    void productChangeRacingWithMovementIsRejectedAndKeepsStock(String method) throws Exception {
        MockHttpServletRequestBuilder request =
                switch (method) {
                    case "PUT" -> put("/api/v1/products/{id}", productId).content(productBody("L"));
                    case "PATCH" ->
                        patch("/api/v1/products/{id}/status", productId).content("{\"active\": false}");
                    default -> delete("/api/v1/products/{id}", productId);
                };

        List<MockHttpServletResponse> responses = requestsDuring(
                () -> jdbcTemplate.update(
                        "UPDATE products SET current_stock = 5, version = version + 1 WHERE id = ?::uuid", productId),
                1,
                () -> mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON)));

        assertThat(responses.getFirst().getStatus()).isEqualTo(409);
        assertThat(currentStock()).isEqualByComparingTo("5");
    }

    @Test
    void entryRacingWithSupplierDeactivationIsRejected() throws Exception {
        String supplierId = createSupplier();

        List<MockHttpServletResponse> responses = requestsDuring(
                () -> jdbcTemplate.update(
                        "UPDATE suppliers SET active = false, version = version + 1 WHERE id = ?::uuid", supplierId),
                1,
                () -> entry("5", supplierId));

        assertThat(responses.getFirst().getStatus()).isEqualTo(409);
        assertThat(responses.getFirst().getContentAsString()).contains("Supplier is inactive");
        assertThat(currentStock()).isEqualByComparingTo("0");
        assertThat(movementCount()).isZero();
    }

    private List<MockHttpServletResponse> simultaneousExits(int requests, String quantity) throws Exception {
        return requestsDuring(
                () -> jdbcTemplate.queryForList("SELECT id FROM products WHERE id = ?::uuid FOR UPDATE", productId),
                requests,
                () -> exit(quantity));
    }

    /** Commits {@code lockingStatement} only after every request is waiting for its lock, so they always overlap. */
    private List<MockHttpServletResponse> requestsDuring(
            Runnable lockingStatement, int requests, Callable<ResultActions> request) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(requests)) {
            List<Future<MockHttpServletResponse>> futures = new ArrayList<>();
            new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
                lockingStatement.run();
                for (int i = 0; i < requests; i++) {
                    futures.add(executor.submit(() -> request.call().andReturn().getResponse()));
                }
                awaitBlockedRequests(requests);
            });
            List<MockHttpServletResponse> responses = new ArrayList<>();
            for (Future<MockHttpServletResponse> future : futures) {
                responses.add(future.get(LOCK_WAIT_LIMIT.toSeconds(), TimeUnit.SECONDS));
            }
            return responses;
        }
    }

    private void awaitBlockedRequests(int expected) {
        Instant deadline = Instant.now().plus(LOCK_WAIT_LIMIT);
        while (jdbcTemplate.queryForObject(
                        "SELECT count(DISTINCT pid) FROM pg_locks WHERE NOT granted", Integer.class)
                < expected) {
            if (Instant.now().isAfter(deadline)) {
                throw new IllegalStateException("Requests did not reach the row lock");
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    private ResultActions entry(String quantity, String supplierId) throws Exception {
        return postJson("/api/v1/movements/entries", movementBody(productId, quantity, supplierId));
    }

    private ResultActions exit(String quantity) throws Exception {
        return postJson("/api/v1/movements/exits", movementBody(productId, quantity, null));
    }

    private ResultActions updateProduct(String unit) throws Exception {
        return mockMvc.perform(put("/api/v1/products/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(productBody(unit)));
    }

    private void deactivate(String resource, String id) throws Exception {
        mockMvc.perform(patch("/api/v1/{resource}/{id}/status", resource, id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk());
    }

    private String createSupplier() throws Exception {
        return idOf(postJson("/api/v1/suppliers", "{\"name\": \"Acme\"}").andExpect(status().isCreated()));
    }

    private BigDecimal currentStock() {
        return jdbcTemplate.queryForObject(
                "SELECT current_stock FROM products WHERE id = ?::uuid", BigDecimal.class, productId);
    }

    private BigDecimal stockFromHistory() {
        return jdbcTemplate.queryForObject(
                "SELECT sum(CASE type WHEN 'ENTRY' THEN quantity ELSE -quantity END) FROM stock_movements"
                        + " WHERE product_id = ?::uuid",
                BigDecimal.class,
                productId);
    }

    private int movementCount() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM stock_movements", Integer.class);
    }

    private void insertMovement(String type, int quantity) {
        jdbcTemplate.update(
                "INSERT INTO stock_movements (id, product_id, type, quantity, reason, created_at)"
                        + " VALUES (gen_random_uuid(), ?::uuid, ?, ?, 'Test', now())",
                productId,
                type,
                quantity);
    }

    private String productBody(String unit) {
        return """
                {"name": "Rice", "sku": "RICE", "unit": "%s", "minimumStock": 1, "categoryId": "%s"}
                """.formatted(unit, categoryId);
    }

    private static String movementBody(String productId, String quantity, String supplierId) {
        String supplier = supplierId == null ? "null" : "\"" + supplierId + "\"";
        return """
                {"productId": "%s", "quantity": %s, "reason": "Test", "supplierId": %s}
                """.formatted(productId, quantity, supplier);
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
