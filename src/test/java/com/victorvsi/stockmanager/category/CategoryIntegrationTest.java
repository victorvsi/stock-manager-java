package com.victorvsi.stockmanager.category;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;

class CategoryIntegrationTest extends AbstractIntegrationTest {

    @Test
    void createdCategoryCanBeFetched() throws Exception {
        String id = createCategory("Beverages");

        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Beverages"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void listIsSortedByName() throws Exception {
        createCategory("Snacks");
        createCategory("Beverages");

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Beverages"))
                .andExpect(jsonPath("$.items[1].name").value("Snacks"));
    }

    @Test
    void rejectsDuplicateNameIgnoringCase() throws Exception {
        createCategory("Beverages");

        postJson("/api/v1/categories", """
                        {"name": "BEVERAGES"}
                        """)
                .andExpect(status().isConflict());
    }

    @Test
    void categoryCanBeRenamedToADifferentCaseOfItsOwnName() throws Exception {
        String id = createCategory("beverages");

        mockMvc.perform(put("/api/v1/categories/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Beverages"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Beverages"));
    }

    @Test
    void databaseRejectsDuplicateNameIgnoringCase() {
        jdbcTemplate.update(insertCategory(), "Beverages");

        assertThatThrownBy(() -> jdbcTemplate.update(insertCategory(), "beverages"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unusedCategoryCanBeDeleted() throws Exception {
        String id = createCategory("Beverages");

        mockMvc.perform(delete("/api/v1/categories/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/categories/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void categoryWithProductsCannotBeDeleted() throws Exception {
        String id = createCategory("Beverages");
        postJson("/api/v1/products", """
                        {"name": "Cola", "sku": "COLA", "unit": "UN", "minimumStock": 0, "categoryId": "%s"}
                        """.formatted(id))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/categories/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Category has products and cannot be deleted"));
        mockMvc.perform(get("/api/v1/categories/{id}", id)).andExpect(status().isOk());
    }

    private static String insertCategory() {
        return "INSERT INTO categories (id, name, created_at, updated_at) VALUES (gen_random_uuid(), ?, now(), now())";
    }
}
