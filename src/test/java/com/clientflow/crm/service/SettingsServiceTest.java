package com.clientflow.crm.service;

import com.clientflow.crm.dto.SettingsForm;
import com.clientflow.crm.entity.AppUser;
import com.clientflow.crm.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettingsServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private SettingsService settingsService;

    private final UserDetails principal = User.withUsername("admin")
            .password("oldHash")
            .roles("ADMIN")
            .build();

    @Test
    void changePasswordUpdatesHashWhenValid() {
        AppUser user = new AppUser("admin", "oldHash", "ADMIN");
        SettingsForm form = form("oldPass", "newPass123", "newPass123");

        when(appUserRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true);
        when(passwordEncoder.matches("newPass123", "oldHash")).thenReturn(false);
        when(passwordEncoder.encode("newPass123")).thenReturn("newHash");

        settingsService.changePassword(principal, form);

        assertThat(user.getPasswordHash()).isEqualTo("newHash");
        verify(appUserRepository).save(user);
    }

    @Test
    void changePasswordRejectsIncorrectCurrentPassword() {
        AppUser user = new AppUser("admin", "oldHash", "ADMIN");
        SettingsForm form = form("wrongPass", "newPass123", "newPass123");

        when(appUserRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPass", "oldHash")).thenReturn(false);

        assertThatThrownBy(() -> settingsService.changePassword(principal, form))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Current password is incorrect");
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void changePasswordRejectsConfirmationMismatch() {
        AppUser user = new AppUser("admin", "oldHash", "ADMIN");
        SettingsForm form = form("oldPass", "newPass123", "different123");

        when(appUserRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> settingsService.changePassword(principal, form))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("New password and confirmation password do not match");
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void changePasswordRejectsReusingCurrentPassword() {
        AppUser user = new AppUser("admin", "oldHash", "ADMIN");
        SettingsForm form = form("oldPass", "oldPass", "oldPass");

        when(appUserRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> settingsService.changePassword(principal, form))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("New password must be different from your current password");
        verify(appUserRepository, never()).save(any());
    }

    private SettingsForm form(String current, String next, String confirm) {
        SettingsForm form = new SettingsForm();
        form.setCurrentPassword(current);
        form.setNewPassword(next);
        form.setConfirmPassword(confirm);
        return form;
    }
}
