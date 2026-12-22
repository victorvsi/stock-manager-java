package com.victorvsi.stockmanager.supplier;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.supplier.controller.SupplierController;
import com.victorvsi.stockmanager.supplier.dto.SupplierRequest;
import com.victorvsi.stockmanager.supplier.dto.SupplierResponse;
import com.victorvsi.stockmanager.supplier.dto.SupplierStatusRequest;
import com.victorvsi.stockmanager.supplier.service.SupplierService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(SupplierController.class)
class SupplierControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SupplierService supplierService;

    @Test
    void createReturnsCreatedWithLocation() throws Exception {
        UUID id = UUID.randomUUID();
        given(supplierService.create(any(SupplierRequest.class))).willReturn(response(id, true));

        postSupplier("""
                        {"name": "Acme", "document": "12.345.678/0001-90", "email": "sales@acme.example"}
                        """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/suppliers/" + id)))
                .andExpect(jsonPath("$.document").value("12345678000190"));
    }

    @Test
    void createRejectsInvalidEmail() throws Exception {
        postSupplier("""
                        {"name": "Acme", "email": "not-an-email"}
                        """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
        verifyNoInteractions(supplierService);
    }

    @Test
    void createRejectsBlankName() throws Exception {
        postSupplier("""
                        {"name": " "}
                        """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void createRejectsDocumentWithInvalidCharacters() throws Exception {
        postSupplier("""
                        {"name": "Acme", "document": "123#456"}
                        """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("document"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"---", " ./- ", "123456789012345678901"})
    void createRejectsDocumentWithoutLettersOrDigitsOrTooLong(String document) throws Exception {
        postSupplier("""
                        {"name": "Acme", "document": "%s"}
                        """.formatted(document))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("document"));
        verifyNoInteractions(supplierService);
    }

    @ParameterizedTest
    @ValueSource(strings = {" sales@acme.example ", "  "})
    void createAcceptsEmailSurroundedBySpacesOrBlank(String email) throws Exception {
        given(supplierService.create(any(SupplierRequest.class))).willReturn(response(UUID.randomUUID(), true));

        postSupplier("""
                        {"name": "Acme", "email": "%s"}
                        """.formatted(email))
                .andExpect(status().isCreated());
    }

    @Test
    void createRejectsNameLongerThanColumn() throws Exception {
        postSupplier("{\"name\": \"%s\"}".formatted("a".repeat(151)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void updateRejectsInvalidBody() throws Exception {
        mockMvc.perform(put("/api/v1/suppliers/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(supplierService);
    }

    @Test
    void updateStatusRejectsMissingActiveFlag() throws Exception {
        mockMvc.perform(patch("/api/v1/suppliers/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("active"));
    }

    @Test
    void createRejectsPhoneWithLetters() throws Exception {
        postSupplier("""
                        {"name": "Acme", "phone": "call me"}
                        """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("phone"));
    }

    @Test
    void createReturnsConflictForDuplicateDocument() throws Exception {
        given(supplierService.create(any(SupplierRequest.class)))
                .willThrow(new BusinessRuleException("Document already in use: 12345678000190"));

        postSupplier("""
                        {"name": "Acme", "document": "12345678000190"}
                        """)
                .andExpect(status().isConflict());
    }

    @Test
    void updateStatusReturnsSupplier() throws Exception {
        UUID id = UUID.randomUUID();
        given(supplierService.updateStatus(eq(id), eq(new SupplierStatusRequest(false))))
                .willReturn(response(id, false));

        mockMvc.perform(patch("/api/v1/suppliers/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void suppliersCannotBeDeleted() throws Exception {
        mockMvc.perform(delete("/api/v1/suppliers/{id}", UUID.randomUUID()))
                .andExpect(status().isMethodNotAllowed());
    }

    private ResultActions postSupplier(String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/suppliers").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private SupplierResponse response(UUID id, boolean active) {
        return new SupplierResponse(
                id, "Acme", "12345678000190", "sales@acme.example", null, active, Instant.now(), Instant.now());
    }
}
