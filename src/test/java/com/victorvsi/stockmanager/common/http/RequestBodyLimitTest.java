package com.victorvsi.stockmanager.common.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.victorvsi.stockmanager.supplier.controller.SupplierController;
import com.victorvsi.stockmanager.supplier.service.SupplierService;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.FormContentFilter;

@WebMvcTest(SupplierController.class)
class RequestBodyLimitTest {

    private static final int LIMIT = 64 * 1024;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private SupplierService supplierService;

    @Test
    void bodyAboveLimitReturnsContentTooLarge() throws Exception {
        mockMvc.perform(post("/api/v1/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonOfSize(LIMIT + 1)))
                .andExpect(status().isContentTooLarge())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Request body too large"));
        verifyNoInteractions(supplierService);
    }

    @Test
    void bodyAtLimitIsAccepted() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/suppliers/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonOfSize(LIMIT)))
                .andExpect(status().isOk());
        verify(supplierService).updateStatus(any(), any());
    }

    @Test
    void bodyWithoutDeclaredLengthIsLimitedWhileReading() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(new byte[LIMIT + 1]);

        new RequestBodyLimitFilter().doFilter(request, new MockHttpServletResponse(), (limited, response) -> {
            assertThat(limited.getInputStream().readNBytes(LIMIT)).hasSize(LIMIT);
            assertThatThrownBy(() -> limited.getInputStream().read()).isInstanceOf(RequestBodyTooLargeException.class);
        });
    }

    @Test
    void jsonWithoutDeclaredLengthAboveLimitReturnsContentTooLarge() throws Exception {
        Filter hideLength = (request, response, chain) -> chain.doFilter(
                new HttpServletRequestWrapper((HttpServletRequest) request) {
                    @Override
                    public long getContentLengthLong() {
                        return -1;
                    }
                },
                response);
        MockMvc chunkedMockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(hideLength, new RequestBodyLimitFilter())
                .build();

        chunkedMockMvc
                .perform(post("/api/v1/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + "a".repeat(LIMIT) + "\"}"))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.title").value("Request body too large"));
        verifyNoInteractions(supplierService);
    }

    // It would read whole form bodies into memory before the limit applies.
    @Test
    void formContentFilterIsDisabled() {
        assertThat(context.getBeanProvider(FormContentFilter.class).stream()).isEmpty();
    }

    private static String jsonOfSize(int size) {
        String json = "{\"name\": \"Acme\", \"active\": true}";
        return json + " ".repeat(size - json.length());
    }
}
