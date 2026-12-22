package com.victorvsi.stockmanager.product;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import com.victorvsi.stockmanager.product.controller.ProductController;
import com.victorvsi.stockmanager.product.dto.ProductRequest;
import com.victorvsi.stockmanager.product.dto.ProductResponse;
import com.victorvsi.stockmanager.product.dto.ProductStatusRequest;
import com.victorvsi.stockmanager.product.entity.Product;
import com.victorvsi.stockmanager.product.entity.Unit;
import com.victorvsi.stockmanager.product.service.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    private static final UUID CATEGORY_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void createReturnsCreatedWithLocation() throws Exception {
        UUID id = UUID.randomUUID();
        given(productService.create(any(ProductRequest.class))).willReturn(response(id, true));

        postProduct(validBody())
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/products/" + id)))
                .andExpect(jsonPath("$.sku").value("COLA-350"))
                .andExpect(jsonPath("$.currentStock").value(0))
                .andExpect(jsonPath("$.category.name").value("Beverages"));
    }

    @Test
    void createRejectsNegativeMinimumStock() throws Exception {
        postProduct(validBody().replace("\"minimumStock\": 5", "\"minimumStock\": -1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("minimumStock"));
        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsMinimumStockWithMoreThanThreeDecimals() throws Exception {
        postProduct(validBody().replace("\"minimumStock\": 5", "\"minimumStock\": 1.2345"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("minimumStock"));
    }

    @Test
    void createRejectsMissingRequiredFields() throws Exception {
        postProduct("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field")
                        .value(containsInAnyOrder(
                                "categoryId", "minimumStock", "name", "sku", "unit")));
    }

    @Test
    void createRejectsSkuWithInvalidCharacters() throws Exception {
        postProduct(validBody().replace("COLA-350", "COLA 350!"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("sku"));
    }

    @Test
    void createRejectsUnknownUnit() throws Exception {
        postProduct(validBody().replace("\"UN\"", "\"LITER\"")).andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsNumericUnit() throws Exception {
        postProduct(validBody().replace("\"UN\"", "1")).andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsNameMadeOfUnicodeSpaces() throws Exception {
        postProduct(validBody().replace("Cola 350 ml", "\\u2003\\u00a0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void createRejectsNullCharacterInDescription() throws Exception {
        postProduct(validBody().replace("\"name\": \"Cola 350 ml\",", "\"name\": \"Cola\", \"description\": \"a\\u0000b\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"));
    }

    @Test
    void createRejectsMinimumStockWithHugeExponent() throws Exception {
        postProduct(validBody().replace("\"minimumStock\": 5", "\"minimumStock\": 1e2147483647"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void createRejectsMinimumStockAboveColumnRange() throws Exception {
        postProduct(validBody().replace("\"minimumStock\": 5", "\"minimumStock\": 1000000000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("minimumStock"));
    }

    @Test
    void updateReturnsConflictWhenProductWasModifiedConcurrently() throws Exception {
        UUID id = UUID.randomUUID();
        given(productService.update(eq(id), any(ProductRequest.class)))
                .willThrow(new ObjectOptimisticLockingFailureException(Product.class, id));

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent modification"));
    }

    @Test
    void createReturnsNotFoundForMissingCategory() throws Exception {
        given(productService.create(any(ProductRequest.class)))
                .willThrow(new ResourceNotFoundException("Category", CATEGORY_ID));

        postProduct(validBody()).andExpect(status().isNotFound());
    }

    @Test
    void createReturnsConflictForDuplicateSku() throws Exception {
        given(productService.create(any(ProductRequest.class)))
                .willThrow(new BusinessRuleException("SKU already in use: COLA-350"));

        postProduct(validBody())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("SKU already in use: COLA-350"));
    }

    @Test
    void updateStatusReturnsProduct() throws Exception {
        UUID id = UUID.randomUUID();
        given(productService.updateStatus(eq(id), eq(new ProductStatusRequest(false))))
                .willReturn(response(id, false));

        mockMvc.perform(patch("/api/v1/products/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void updateStatusRejectsMissingActiveFlag() throws Exception {
        mockMvc.perform(patch("/api/v1/products/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("active"));
    }

    private ResultActions postProduct(String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String validBody() {
        return """
                {
                  "name": "Cola 350 ml",
                  "sku": "COLA-350",
                  "unit": "UN",
                  "minimumStock": 5,
                  "categoryId": "%s"
                }
                """.formatted(CATEGORY_ID);
    }

    private ProductResponse response(UUID id, boolean active) {
        return new ProductResponse(
                id,
                "Cola 350 ml",
                null,
                "COLA-350",
                Unit.UN,
                new BigDecimal("0.000"),
                new BigDecimal("5.000"),
                new ProductResponse.CategorySummary(CATEGORY_ID, "Beverages"),
                active,
                Instant.now(),
                Instant.now());
    }
}
