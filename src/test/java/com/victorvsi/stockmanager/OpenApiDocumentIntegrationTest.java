package com.victorvsi.stockmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OpenApiDocumentIntegrationTest extends AbstractIntegrationTest {

    @ParameterizedTest
    @CsvSource({
        "/api/v1/categories, post, 201 400 409",
        "/api/v1/products, post, 201 400 404 409",
        "/api/v1/suppliers, post, 201 400 409",
        "/api/v1/movements/entries, post, 201 400 404 409",
        "/api/v1/movements/exits, post, 201 400 404 409",
        "/api/v1/products, get, 200 400",
        "/api/v1/products/{id}, get, 200 400 404",
        "/api/v1/products/{id}, delete, 204 400 404 409"
    })
    void documentsTheStatusCodesOfEachOperation(String path, String method, String expected) throws Exception {
        String document =
                mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();

        Map<String, Object> responses = JsonPath.read(document, "$.paths['%s'].%s.responses".formatted(path, method));

        assertThat(responses.keySet()).containsExactlyInAnyOrder(expected.split(" "));
    }
}
