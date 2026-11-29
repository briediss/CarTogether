package lt.cartogether.controller;

import lt.cartogether.config.SecurityConfig;
import lt.cartogether.model.TenantSettings;
import lt.cartogether.model.User;
import lt.cartogether.repository.TenantSettingsRepository;
import lt.cartogether.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TenantSettingsController.class)
@Import(SecurityConfig.class)
@EnableWebSecurity
class TenantSettingsSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TenantSettingsRepository settingsRepository;

    @BeforeEach
    void setUp(){
        User titas = new User();
        titas.setTenantId(1L);

        User tomas = new User();
        tomas.setTenantId(2L);

        when(userRepository.findByEmail("titas@test.lt")).thenReturn(titas);
        when(userRepository.findByEmail("tomas@test.lt")).thenReturn(tomas);

        when(settingsRepository.findById(1L)).thenReturn(Optional.of(new TenantSettings(1L, 15)));

        when(settingsRepository.findById(2L)).thenReturn(Optional.of(new TenantSettings(2L, 10)));

        when(settingsRepository.save(any(TenantSettings.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void adminCanUpdateSettings() throws Exception{
        mockMvc.perform(patch("/api/tenant-settings")
                        .param("maxDetourMinutes", "12")
                        .with(user("titas@test.lt").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(1))
                .andExpect(jsonPath("$.maxDetourMinutes").value(12));
    }

    @Test
    void userCannotUpdateSettings() throws Exception{
        mockMvc.perform(patch("/api/tenant-settings")
                        .param("maxDetourMinutes", "20")
                        .with(user("tomas@test.lt").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        verify(settingsRepository, never()).save(any());
    }

    @Test
    void userCanReadOwnSettings() throws Exception{
        mockMvc.perform(get("/api/tenant-settings")
                        .with(user("tomas@test.lt").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(2))
                .andExpect(jsonPath("$.maxDetourMinutes").value(10));
    }
}