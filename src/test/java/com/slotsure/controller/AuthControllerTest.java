package com.slotsure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.LoginResponse;
import com.slotsure.dto.RegisterResponse;
import com.slotsure.entity.Role;
import com.slotsure.exception.AccountStatusException;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.DuplicateEmailException;
import com.slotsure.exception.InvalidCredentialsException;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.AuthService;
import com.slotsure.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private DoctorAuthorizationManager doctorAuthorizationManager;

    @Test
    void registerPatient_returnsCreated() throws Exception {
        RegisterResponse response = new RegisterResponse(
                1L, 10L, "Anita Sharma", "anita@example.com", Role.PATIENT, "Patient registered successfully");
        when(authService.register(any())).thenReturn(response);

        String payload = """
                {
                  "fullName": "Anita Sharma",
                  "email": "anita@example.com",
                  "password": "secret123",
                  "role": "PATIENT",
                  "phoneNumber": "9876543210"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.profileId").value(10))
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.message").value("Patient registered successfully"));
    }

    @Test
    void registerDoctor_returnsCreated() throws Exception {
        RegisterResponse response = new RegisterResponse(
                2L, 20L, "Dr. Vikram Rao", "vikram@example.com", Role.DOCTOR, "Doctor registered successfully");
        when(authService.register(any())).thenReturn(response);

        String payload = """
                {
                  "fullName": "Dr. Vikram Rao",
                  "email": "vikram@example.com",
                  "password": "doctorPass1",
                  "role": "DOCTOR",
                  "specialization": "Cardiology",
                  "qualification": "MBBS, MD",
                  "experience": 8,
                  "consultationFee": 750.00
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(2))
                .andExpect(jsonPath("$.profileId").value(20))
                .andExpect(jsonPath("$.role").value("DOCTOR"))
                .andExpect(jsonPath("$.message").value("Doctor registered successfully"));
    }

    @Test
    void registerInvalidInput_returnsBadRequestWithFieldErrors() throws Exception {
        String payload = """
                {
                  "fullName": "",
                  "email": "not-an-email",
                  "password": "123",
                  "role": "PATIENT"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void registerDuplicateEmail_returnsConflict() throws Exception {
        when(authService.register(any()))
                .thenThrow(new DuplicateEmailException("Email is already registered: anita@example.com"));

        String payload = """
                {
                  "fullName": "Anita Sharma",
                  "email": "anita@example.com",
                  "password": "secret123",
                  "role": "PATIENT",
                  "phoneNumber": "9876543210"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered: anita@example.com"));
    }

    @Test
    void registerAdminRole_returnsBadRequest() throws Exception {
        when(authService.register(any()))
                .thenThrow(new BadRequestException("Public registration is not allowed for ADMIN role"));

        String payload = """
                {
                  "fullName": "Admin User",
                  "email": "admin@example.com",
                  "password": "secret123",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Public registration is not allowed for ADMIN role"));
    }

    @Test
    void loginValidCredentials_returnsOkWithToken() throws Exception {
        LoginResponse response = new LoginResponse(
                "jwt-token-value", "Bearer", 1L, "Anita Sharma",
                "anita@example.com", Role.PATIENT, 86400000L, "Login successful");
        when(authService.login(any())).thenReturn(response);

        String payload = """
                {
                  "email": "anita@example.com",
                  "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-value"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value("anita@example.com"))
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.message").value("Login successful"));
    }

    @Test
    void loginInvalidCredentials_returnsUnauthorized() throws Exception {
        when(authService.login(any()))
                .thenThrow(new InvalidCredentialsException("Invalid email or password"));

        String payload = """
                {
                  "email": "anita@example.com",
                  "password": "wrongPassword"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void loginPendingOrRejectedDoctor_returnsForbidden() throws Exception {
        when(authService.login(any()))
                .thenThrow(new AccountStatusException("Doctor account is pending admin approval"));

        String payload = """
                {
                  "email": "doctor@example.com",
                  "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Doctor account is pending admin approval"));
    }
}
