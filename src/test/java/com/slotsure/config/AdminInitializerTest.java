package com.slotsure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
    }

    @Test
    void run_createsInitialAdmin_whenValidEnvConfiguredAndNoAdminExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("admin@slotsure.com")).thenReturn(false);

        AdminInitializer initializer = new AdminInitializer(
                userRepository, passwordEncoder, "Admin@SlotSure.com", "AdminPass123", "Super Admin");

        initializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedAdmin = userCaptor.getValue();
        assertThat(savedAdmin.getFullName()).isEqualTo("Super Admin");
        assertThat(savedAdmin.getEmail()).isEqualTo("admin@slotsure.com");
        assertThat(savedAdmin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(savedAdmin.isEnabled()).isTrue();
        assertThat(savedAdmin.isEmailVerified()).isTrue();
        assertThat(passwordEncoder.matches("AdminPass123", savedAdmin.getPassword())).isTrue();
    }

    @Test
    void run_skipsCreation_whenAdminAlreadyExists() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        AdminInitializer initializer = new AdminInitializer(
                userRepository, passwordEncoder, "admin@slotsure.com", "AdminPass123", "Super Admin");

        initializer.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void run_skipsCreation_whenCredentialsMissingOrInvalid() {
        AdminInitializer missingCredentials = new AdminInitializer(
                userRepository, passwordEncoder, "", "", "Super Admin");
        missingCredentials.run(new DefaultApplicationArguments());

        AdminInitializer invalidEmail = new AdminInitializer(
                userRepository, passwordEncoder, "not-an-email", "AdminPass123", "Super Admin");
        invalidEmail.run(new DefaultApplicationArguments());

        AdminInitializer shortPassword = new AdminInitializer(
                userRepository, passwordEncoder, "admin@slotsure.com", "123", "Super Admin");
        shortPassword.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void run_skipsCreation_whenEmailAlreadyUsedByNonAdmin() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("admin@slotsure.com")).thenReturn(true);

        AdminInitializer initializer = new AdminInitializer(
                userRepository, passwordEncoder, "admin@slotsure.com", "AdminPass123", "Super Admin");

        initializer.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
    }
}
