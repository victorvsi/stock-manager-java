package com.victorvsi.stockmanager.category;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.category.controller.CategoryController;
import com.victorvsi.stockmanager.category.dto.CategoryRequest;
import com.victorvsi.stockmanager.category.dto.CategoryResponse;
import com.victorvsi.stockmanager.category.service.CategoryService;
import com.victorvsi.stockmanager.common.exception.BusinessRuleException;
import com.victorvsi.stockmanager.common.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategoryController.class)
class CategoryControllerTest {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void createReturnsCreatedWithLocation() throws Exception {
        UUID id = UUID.randomUUID();
        given(categoryService.create(any(CategoryRequest.class)))
                .willReturn(new CategoryResponse(id, "Beverages", null, Instant.now(), Instant.now()));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Beverages"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/categories/" + id)))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Beverages"));
    }

    @Test
    void createRejectsBlankNameWithFieldError() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        verifyNoInteractions(categoryService);
    }

    @Test
    void validationMessagesAreEnglishRegardlessOfAcceptLanguage() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Accept-Language", "pt-BR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
    }

    @Test
    void createRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", PROBLEM_JSON));
    }

    @Test
    void getReturnsNotFoundProblem() throws Exception {
        UUID id = UUID.randomUUID();
        given(categoryService.findById(id)).willThrow(new ResourceNotFoundException("Category", id));

        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Category not found: " + id));
    }

    @Test
    void getRejectsInvalidUuid() throws Exception {
        mockMvc.perform(get("/api/v1/categories/not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void updateReturnsConflictWhenNameIsTaken() throws Exception {
        UUID id = UUID.randomUUID();
        given(categoryService.update(eq(id), any(CategoryRequest.class)))
                .willThrow(new BusinessRuleException("Category name already in use: Beverages"));

        mockMvc.perform(put("/api/v1/categories/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Beverages"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Category name already in use: Beverages"));
    }

    @Test
    void databaseConstraintViolationReturnsConflictWithoutSqlDetails() throws Exception {
        given(categoryService.create(any(CategoryRequest.class)))
                .willThrow(new DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"uk_categories_name_lower\""));

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Beverages"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().string(not(containsString("uk_categories"))))
                .andExpect(content().string(not(containsString("duplicate key"))));
    }

    @Test
    void unexpectedErrorReturnsGenericInternalServerError() throws Exception {
        UUID id = UUID.randomUUID();
        given(categoryService.findById(id)).willThrow(new IllegalStateException("connection pool at jdbc:secret"));

        mockMvc.perform(get("/api/v1/categories/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/categories/{id}", UUID.randomUUID())).andExpect(status().isNoContent());
    }

    @Test
    void deleteReturnsConflictWhenCategoryIsInUse() throws Exception {
        UUID id = UUID.randomUUID();
        willThrow(new BusinessRuleException("Category has products and cannot be deleted"))
                .given(categoryService)
                .delete(id);

        mockMvc.perform(delete("/api/v1/categories/{id}", id)).andExpect(status().isConflict());
    }
}
