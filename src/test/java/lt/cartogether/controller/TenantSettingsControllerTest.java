package lt.cartogether.controller;

import lt.cartogether.model.TenantSettings;
import lt.cartogether.model.User;
import lt.cartogether.repository.TenantSettingsRepository;
import lt.cartogether.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TenantSettingsControllerTest {

    private TenantSettingsController controller;
    private TenantSettingsRepository settingsRepository;
    private UserRepository userRepository;

    private User titas;
    private User tomas;

    @BeforeEach
    void setUp() {
        settingsRepository = mock(TenantSettingsRepository.class);
        userRepository = mock(UserRepository.class);

        controller = new TenantSettingsController(settingsRepository, userRepository);

        titas = new User();
        titas.setTenantId(1L);

        tomas = new User();
        tomas.setTenantId(2L);

        when(userRepository.findByEmail("titas@test.lt")).thenReturn(titas);
        when(userRepository.findByEmail("tomas@test.lt")).thenReturn(tomas);
    }

    @Test
    void userGetsOwnTenantSettings(){
        TenantSettings settings1 = new TenantSettings(1L, 15);
        TenantSettings settings2 = new TenantSettings(2L, 10);

        when(settingsRepository.findById(1L)).thenReturn(Optional.of(settings1));
        when(settingsRepository.findById(2L)).thenReturn(Optional.of(settings2));

        Principal titasPrincipal = () -> "titas@test.lt";
        Principal tomasPrincipal = () -> "tomas@test.lt";

        assertEquals(15, controller.getSettings(titasPrincipal).getMaxDetourMinutes());
        assertEquals(10, controller.getSettings(tomasPrincipal).getMaxDetourMinutes());
    }

    @Test
    void changingTenantSettingsDoesNotChangeOtherTenant(){
        TenantSettings settings1 = new TenantSettings(1L, 15);
        TenantSettings settings2 = new TenantSettings(2L, 10);

        when(settingsRepository.findById(1L)).thenReturn(Optional.of(settings1));
        when(settingsRepository.save(any(TenantSettings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Principal titasPrincipal = () -> "titas@test.lt";

        controller.updateSettings(12, titasPrincipal);

        assertEquals(12, settings1.getMaxDetourMinutes());
        assertEquals(10, settings2.getMaxDetourMinutes());

        verify(settingsRepository).findById(1L);
        verify(settingsRepository, never()).findById(2L);
    }

    @Test
    void invalidDetourIsRejected(){
        Principal titasPrincipal = () -> "titas@test.lt";

        assertThrows(Exception.class, () -> controller.updateSettings(0, titasPrincipal));
        assertThrows(Exception.class, () -> controller.updateSettings(61, titasPrincipal));

        verify(settingsRepository, never()).save(any());
    }
}