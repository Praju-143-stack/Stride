package com.virtualrun.platform.runsafe;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.virtualrun.platform.buddy.AdminBuddyController;
import com.virtualrun.platform.buddy.BuddyController;
import com.virtualrun.platform.buddy.BuddyService;
import com.virtualrun.platform.config.SecurityConfig;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.safety.AdminSafetyController;
import com.virtualrun.platform.safety.SafetyController;
import com.virtualrun.platform.safety.SafetyService;
import com.virtualrun.platform.safety.dto.EmergencyConfigurationResponse;
import com.virtualrun.platform.safety.dto.PublicSharedLocationResponse;
import com.virtualrun.platform.security.CustomUserDetailsService;
import com.virtualrun.platform.security.JwtAuthenticationFilter;
import com.virtualrun.platform.security.JwtService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        SafetyController.class,
        AdminSafetyController.class,
        BuddyController.class,
        AdminBuddyController.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:8080"
})
class RunSafeSecurityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService customUserDetailsService;
    @MockitoBean private SafetyService safetyService;
    @MockitoBean private BuddyService buddyService;
    @MockitoBean private GpsRunService gpsRunService;

    @Test
    void publicSafetyConfigAndActiveShareEndpointsWorkWhilePrivateEndpointsRequireAuth() throws Exception {
        when(safetyService.getConfiguration()).thenReturn(new EmergencyConfigurationResponse(
                1L, "India", "112", "108", "Verify regional numbers.",
                "Stop and hydrate.", "Dizziness", "Thirst", "Chest pain", "Not medical advice", "Call 112",
                LocalDateTime.now()
        ));
        when(safetyService.getPublicSharedLocation("tok123")).thenReturn(new PublicSharedLocationResponse(
                "Arjun", "ASSISTANCE_REQUESTED", 12.9716, 77.5946, 15.0, true, LocalDateTime.now(), "Need water"
        ));

        mockMvc.perform(get("/api/safety/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emergencyServiceNumber").value("112"));

        mockMvc.perform(get("/api/safety/share/tok123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationSharingActive").value(true));

        mockMvc.perform(get("/api/safety/contacts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/buddy/discover"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void participantCannotAccessAdminSafetyOrBuddyEndpointsWhileAdminCan() throws Exception {
        when(safetyService.listSanitizedIncidentsForAdmin()).thenReturn(List.of());
        when(buddyService.listAllReportsForAdmin()).thenReturn(List.of());
        when(gpsRunService.listAllRunsForAdmin()).thenReturn(List.of());

        mockMvc.perform(put("/api/admin/safety/config")
                        .with(user("runner@test.local").roles("PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/users/2/restrict")
                        .with(user("runner@test.local").roles("PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restricted\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/buddy/reports")
                        .with(user("runner@test.local").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/safety/incidents")
                        .with(user("admin@stridepulse.local").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/buddy/reports")
                        .with(user("admin@stridepulse.local").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/gps-runs")
                        .with(user("admin@stridepulse.local").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
