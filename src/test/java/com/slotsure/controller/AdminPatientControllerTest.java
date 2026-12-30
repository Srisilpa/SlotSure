
package com.slotsure.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.slotsure.dto.AdminPatientResponse;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.AdminPatientService;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.exception.BadRequestException;

@WebMvcTest(AdminPatientController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        DoctorAuthorizationManager.class
})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-admin-controller-test-secret-key-32-bytes",
        "jwt.expiration-ms=3600000"
})
class AdminPatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdminPatientService adminPatientService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void adminPatientEndpointsWithoutToken_returnUnauthorized() throws Exception {

        mockMvc.perform(get("/api/admin/patients"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/patients/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/admin/patients/1/disable"))
        .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/admin/patients/1/enable"))
        .andExpect(status().isUnauthorized());
    }

    @Test
    void adminPatientEndpointsWithNonAdminToken_returnForbidden() throws Exception {

        String patientToken = createToken(1L, "patient@test.com", Role.PATIENT);
        String doctorToken = createToken(2L, "doctor@test.com", Role.DOCTOR);

        mockMvc.perform(get("/api/admin/patients")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/patients/1")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/patients/1/disable")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/patients/1/enable")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllPatientsWithAdminToken_returnsPatients() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.getAllPatients(null))
                .thenReturn(List.of(createPatientResponse()));

        mockMvc.perform(get("/api/admin/patients")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientId").value(10))
                .andExpect(jsonPath("$[0].userId").value(101))
                .andExpect(jsonPath("$[0].fullName").value("Test Patient"))
                .andExpect(jsonPath("$[0].email").value("patient@test.com"))
                .andExpect(jsonPath("$[0].phoneNumber").value("9876543210"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].emailVerified").value(true));
    }

    @Test
    void getPatientsWithSearch_returnsMatchingPatients() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.getAllPatients("Siri"))
                .thenReturn(List.of(createPatientResponse()));

        mockMvc.perform(get("/api/admin/patients")
                .param("search", "Siri")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientId").value(10));

        verify(adminPatientService).getAllPatients("Siri");
    }

    @Test
    void getPatientByIdWithAdminToken_returnsDetails() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.getPatientById(10L))
                .thenReturn(createPatientResponse());

        mockMvc.perform(get("/api/admin/patients/10")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(10))
                .andExpect(jsonPath("$.fullName").value("Test Patient"))
                .andExpect(jsonPath("$.email").value("patient@test.com"));
    }

    @Test
    void getPatientById_whenNotFound_returns404() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.getPatientById(999L))
                .thenThrow(new ResourceNotFoundException("Patient not found"));

        mockMvc.perform(get("/api/admin/patients/999")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient not found"));
    }

    @Test
    void enablePatientWithAdminToken_returnsEnabledPatient() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        AdminPatientResponse response = new AdminPatientResponse(
                10L,
                101L,
                "Test Patient",
                "patient@test.com",
                "9876543210",
                true,
                true,
                LocalDateTime.of(2026, 12, 1, 10, 0)
        );

        when(adminPatientService.enablePatient(10L))
                .thenReturn(response);

        mockMvc.perform(patch("/api/admin/patients/10/enable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(10))
                .andExpect(jsonPath("$.enabled").value(true));

        verify(adminPatientService).enablePatient(10L);
    }

    @Test
    void enablePatient_whenNotFound_returns404() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.enablePatient(999L))
                .thenThrow(new ResourceNotFoundException("Patient not found"));

        mockMvc.perform(patch("/api/admin/patients/999/enable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient not found"));
    }

    @Test
    void enablePatient_whenInvalidId_returns400() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.enablePatient(0L))
                .thenThrow(new BadRequestException("Valid patient ID is required"));

        mockMvc.perform(patch("/api/admin/patients/0/enable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valid patient ID is required"));
    }
    private AdminPatientResponse createPatientResponse() {

        return new AdminPatientResponse(
                10L,
                101L,
                "Test Patient",
                "patient@test.com",
                "9876543210",
                true,
                true,
                LocalDateTime.of(2026, 12, 1, 10, 0)
        );
    }

    private String createToken(Long id, String email, Role role) {

        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);

        return jwtService.generateToken(user);
    }
    @Test
    void disablePatientWithAdminToken_returnsDisabledPatient() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        AdminPatientResponse response = new AdminPatientResponse(
                10L,
                101L,
                "Test Patient",
                "patient@test.com",
                "9876543210",
                false,
                true,
                LocalDateTime.of(2026, 12, 1, 10, 0)
        );

        when(adminPatientService.disablePatient(10L))
                .thenReturn(response);

        mockMvc.perform(patch("/api/admin/patients/10/disable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientId").value(10))
                .andExpect(jsonPath("$.enabled").value(false));

        verify(adminPatientService).disablePatient(10L);
    }

    @Test
    void disablePatient_whenNotFound_returns404() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.disablePatient(999L))
                .thenThrow(new ResourceNotFoundException("Patient not found"));

        mockMvc.perform(patch("/api/admin/patients/999/disable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Patient not found"));
    }

    @Test
    void disablePatient_whenInvalidId_returns400() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminPatientService.disablePatient(0L))
                .thenThrow(new BadRequestException("Valid patient ID is required"));

        mockMvc.perform(patch("/api/admin/patients/0/disable")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valid patient ID is required"));
    }
}
