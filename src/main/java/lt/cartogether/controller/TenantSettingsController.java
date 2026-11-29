package lt.cartogether.controller;

import lt.cartogether.model.TenantSettings;
import lt.cartogether.model.User;
import lt.cartogether.repository.TenantSettingsRepository;
import lt.cartogether.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

@RestController
@RequestMapping("/api/tenant-settings")
public class TenantSettingsController {

    private final TenantSettingsRepository tenantSettingsRepository;
    private final UserRepository userRepository;

    public TenantSettingsController(TenantSettingsRepository tenantSettingsRepository, UserRepository userRepository){
        this.tenantSettingsRepository = tenantSettingsRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public TenantSettings getSettings(Principal principal){
        User user = getCurrentUser(principal);

        return tenantSettingsRepository.findById(user.getTenantId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant settings not found"));
    }

    @PatchMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TenantSettings updateSettings(@RequestParam int maxDetourMinutes, Principal principal){
        User user = getCurrentUser(principal);

        if (maxDetourMinutes < 1 || maxDetourMinutes > 60){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Max detour must be between 1 and 60 minutes");
        }

        TenantSettings settings = tenantSettingsRepository.findById(user.getTenantId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant settings not found"));

        settings.setMaxDetourMinutes(maxDetourMinutes);

        return tenantSettingsRepository.save(settings);
    }

    private User getCurrentUser(Principal principal){
        return userRepository.findByEmail(principal.getName());
    }
}
