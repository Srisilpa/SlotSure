package com.slotsure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.RegisterResponse;
import com.slotsure.entity.Role;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.DuplicateEmailException;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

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
}
