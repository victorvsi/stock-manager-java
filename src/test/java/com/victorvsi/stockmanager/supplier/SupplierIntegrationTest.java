package com.victorvsi.stockmanager.supplier;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.victorvsi.stockmanager.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;

class SupplierIntegrationTest extends AbstractIntegrationTest {

    @Test
    void createdSupplierCanBeFetched() throws Exception {
        String id = createSupplier("Acme", "\"12.345.678/0001-90\"");

        mockMvc.perform(get("/api/v1/suppliers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.document").value("12345678000190"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void rejectsSameDocumentWithDifferentFormatting() throws Exception {
        createSupplier("Acme", "\"12.345.678/0001-90\"");

        postJson("/api/v1/suppliers", """
                        {"name": "Other", "document": "12345678000190"}
                        """).andExpect(status().isConflict());
    }

    @Test
    void allowsSeveralSuppliersWithoutDocument() throws Exception {
        createSupplier("Acme", "null");
        createSupplier("Globex", "null");

        mockMvc.perform(get("/api/v1/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].name").value("Acme"));
    }

    @Test
    void updateCanKeepOwnDocument() throws Exception {
        String id = createSupplier("Acme", "\"12345678000190\"");

        mockMvc.perform(put("/api/v1/suppliers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Acme Ltd", "document": "12.345.678/0001-90", "phone": "+55 11 4000-1000"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Ltd"))
                .andExpect(jsonPath("$.phone").value("+55 11 4000-1000"));
    }

    @Test
    void supplierCanBeDeactivated() throws Exception {
        String id = createSupplier("Acme", "null");

        mockMvc.perform(patch("/api/v1/suppliers/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/suppliers/{id}", id))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void databaseRejectsDuplicateDocument() throws Exception {
        createSupplier("Acme", "\"12345678000190\"");

        assertThatThrownBy(
                        () -> jdbcTemplate.update("INSERT INTO suppliers (id, name, document, created_at, updated_at)"
                                + " VALUES (gen_random_uuid(), 'Other', '12345678000190', now(), now())"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uk_suppliers_document")
                .hasMessageNotContaining("(12345678000190)");
    }

    @Test
    void updateRejectsDocumentOfAnotherSupplier() throws Exception {
        createSupplier("Acme", "\"12345678000190\"");
        String id = createSupplier("Globex", "null");

        mockMvc.perform(put("/api/v1/suppliers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Globex", "document": "12.345.678/0001-90"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void databaseRejectsUnnormalizedDocument() {
        assertThatThrownBy(
                        () -> jdbcTemplate.update("INSERT INTO suppliers (id, name, document, created_at, updated_at)"
                                + " VALUES (gen_random_uuid(), 'Acme', '12.345', now(), now())"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private String createSupplier(String name, String documentJson) throws Exception {
        String body = postJson("/api/v1/suppliers", """
                        {"name": "%s", "document": %s}
                        """.formatted(name, documentJson))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
