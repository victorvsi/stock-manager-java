package com.victorvsi.stockmanager.movement;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.movement.controller.StockMovementController;
import com.victorvsi.stockmanager.movement.dto.StockEntryRequest;
import com.victorvsi.stockmanager.movement.dto.StockMovementResponse;
import com.victorvsi.stockmanager.movement.entity.MovementType;
import com.victorvsi.stockmanager.movement.service.StockMovementService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(StockMovementController.class)
class StockMovementControllerTest {

    private static final UUID PRODUCT_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StockMovementService stockMovementService;

    @Test
    void entryReturnsCreatedWithMovementLocation() throws Exception {
        UUID id = UUID.randomUUID();
        given(stockMovementService.registerEntry(any(StockEntryRequest.class)))
                .willReturn(new StockMovementResponse(
                        id,
                        MovementType.ENTRY,
                        new BigDecimal("10.000"),
                        "Purchase",
                        new StockMovementResponse.ProductSummary(PRODUCT_ID, "Rice", "RICE"),
                        null,
                        Instant.now()));

        postMovement("entries", "10")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/movements/" + id)))
                .andExpect(jsonPath("$.type").value("ENTRY"));
    }

    @ParameterizedTest
    @CsvSource({
        "entries, 0", "entries, -1", "entries, 1.2345", "entries, 1000000000", "entries, 1e-2147483647",
        "exits, 0", "exits, -1", "exits, 1.2345", "exits, 1000000000", "exits, 1e2147483647"
    })
    void rejectsInvalidQuantity(String path, String quantity) throws Exception {
        postMovement(path, quantity)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("quantity"));
        verifyNoInteractions(stockMovementService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"entries", "exits"})
    void rejectsMissingFields(String path) throws Exception {
        mockMvc.perform(post("/api/v1/movements/" + path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("productId", "quantity", "reason")));
    }

    @Test
    void lockFailureReturnsConflict() throws Exception {
        given(stockMovementService.registerEntry(any(StockEntryRequest.class)))
                .willThrow(new CannotAcquireLockException("deadlock detected"));

        postMovement("entries", "1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent modification"));
    }

    @Test
    void movementsCannotBeChangedOrDeleted() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/movements/{id}", id)).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(delete("/api/v1/movements/{id}", id)).andExpect(status().isMethodNotAllowed());
    }

    private ResultActions postMovement(String path, String quantity) throws Exception {
        return mockMvc.perform(post("/api/v1/movements/" + path)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"productId": "%s", "quantity": %s, "reason": "Test"}
                        """.formatted(PRODUCT_ID, quantity)));
    }
}
