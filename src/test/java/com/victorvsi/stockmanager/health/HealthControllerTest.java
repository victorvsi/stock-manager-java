package com.victorvsi.stockmanager.health;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DataSource dataSource;

    @Test
    void returnsUpWhenDatabaseConnectionIsValid() throws Exception {
        Connection connection = mock(Connection.class);
        given(connection.isValid(anyInt())).willReturn(true);
        given(dataSource.getConnection()).willReturn(connection);

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));

        verify(connection).close();
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseIsUnreachable() throws Exception {
        given(dataSource.getConnection()).willThrow(new SQLException("connection refused"));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.database").value("DOWN"))
                .andExpect(content().string(not(containsString("connection refused"))));
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseConnectionIsInvalid() throws Exception {
        Connection connection = mock(Connection.class);
        given(connection.isValid(anyInt())).willReturn(false);
        given(dataSource.getConnection()).willReturn(connection);

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.database").value("DOWN"));

        verify(connection).close();
    }
}
