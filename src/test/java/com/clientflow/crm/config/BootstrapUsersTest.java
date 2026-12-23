package com.clientflow.crm.config;

import com.clientflow.crm.entity.AppUser;
import com.clientflow.crm.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BootstrapUsersTest {

    @Mock
    private AppUserRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private final BootstrapUsers bootstrapUsers = new BootstrapUsers();

    @Test
    void createsAdminAndSalesAccountsWhenMissing() throws Exception {
        when(repository.existsByUsernameIgnoreCase("admin")).thenReturn(false);
        when(repository.existsByUsernameIgnoreCase("sales")).thenReturn(false);
        when(passwordEncoder.encode("adminPass")).thenReturn("hashedAdmin");
        when(passwordEncoder.encode("salesPass")).thenReturn("hashedSales");

        ApplicationRunner runner = bootstrapUsers.bootstrapAccounts(
                repository, passwordEncoder,
                " admin ", "adminPass",
                "sales", "salesPass"
        );
        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository, times(2)).save(captor.capture());

        List<AppUser> saved = captor.getAllValues();
        assertThat(saved).extracting(AppUser::getUsername, AppUser::getPasswordHash, AppUser::getRole)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("admin", "hashedAdmin", "ADMIN"),
                        org.assertj.core.groups.Tuple.tuple("sales", "hashedSales", "SALES")
                );
    }

    @Test
    void skipsExistingOrBlankAccounts() throws Exception {
        when(repository.existsByUsernameIgnoreCase("admin")).thenReturn(true);

        ApplicationRunner runner = bootstrapUsers.bootstrapAccounts(
                repository, passwordEncoder,
                "admin", "adminPass",
                "   ", "salesPass"
        );
        runner.run(new DefaultApplicationArguments());

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
