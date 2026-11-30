package com.virtualrun.platform.health;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.virtualrun.platform.config.SecurityConfig;
import com.virtualrun.platform.health.HealthResponse.DatabaseHealth;
import com.virtualrun.platform.security.CustomUserDetailsService;
import com.virtualrun.platform.security.JwtAuthenticationFilter;
import com.virtualrun.platform.security.JwtService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:8080"
})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void returnsOkWhenDatabaseIsConnected() throws Exception {
        HealthResponse upResponse = new HealthResponse(
                "UP",
                "virtual-run-platform",
                "0.1.0-SNAPSHOT",
                Instant.now(),
                new DatabaseHealth("CONNECTED", "MySQL", "virtual_run_db", "8.4.0", 4L, "OK")
        );
        when(healthService.checkHealth()).thenReturn(upResponse);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.status").value("CONNECTED"))
                .andExpect(jsonPath("$.database.databaseName").value("virtual_run_db"));
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseIsDisconnected() throws Exception {
        HealthResponse degradedResponse = new HealthResponse(
                "DEGRADED",
                "virtual-run-platform",
                "0.1.0-SNAPSHOT",
                Instant.now(),
                new DatabaseHealth("DISCONNECTED", "MySQL", null, null, 5L, "Connection failed")
        );
        when(healthService.checkHealth()).thenReturn(degradedResponse);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DEGRADED"))
                .andExpect(jsonPath("$.database.status").value("DISCONNECTED"));
    }

    @Test
    void protectsUnregisteredApiRoutesByDefault() throws Exception {
        mockMvc.perform(get("/api/registrations/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }
}
