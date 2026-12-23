package com.clientflow.crm.service;

import com.clientflow.crm.entity.AppUser;
import com.clientflow.crm.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsernameReturnsUserDetailsWithRoleAndEnabledState() {
        AppUser user = new AppUser("admin", "bcryptHash", "ADMIN");
        when(appUserRepository.findByUsernameIgnoreCase("ADMIN"))
                .thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("ADMIN");

        assertThat(details.getUsername()).isEqualTo("admin");
        assertThat(details.getPassword()).isEqualTo("bcryptHash");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void loadUserByUsernameRespectsDisabledAccount() {
        AppUser user = new AppUser("sales", "hash", "SALES");
        user.setEnabled(false);
        when(appUserRepository.findByUsernameIgnoreCase("sales"))
                .thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("sales");

        assertThat(details.isEnabled()).isFalse();
        assertThat(details.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_SALES");
    }

    @Test
    void loadUserByUsernameThrowsWhenNotFound() {
        when(appUserRepository.findByUsernameIgnoreCase("unknown"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("unknown"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Invalid username or password");
    }
}
