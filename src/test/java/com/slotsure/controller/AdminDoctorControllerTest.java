
package com.slotsure.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.AdminDoctorService;

@WebMvcTest(AdminDoctorController.class)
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
class AdminDoctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdminDoctorService adminDoctorService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void adminDoctorEndpointsWithoutToken_returnUnauthorized() throws Exception {

        mockMvc.perform(get("/api/admin/doctors"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/doctors/manage/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminDoctorEndpointsWithNonAdminToken_returnForbidden() throws Exception {

        String patientToken = createToken(1L, "patient@test.com", Role.PATIENT);
        String doctorToken = createToken(2L, "doctor@test.com", Role.DOCTOR);

        mockMvc.perform(get("/api/admin/doctors")
                .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/doctors/manage/1")
                .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllDoctorsWithAdminToken_returnsDoctors() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getAllDoctors(null, null))
                .thenReturn(List.of(createDoctorResponse()));

        mockMvc.perform(get("/api/admin/doctors")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].doctorId").value(10))
                .andExpect(jsonPath("$[0].userId").value(101))
                .andExpect(jsonPath("$[0].fullName").value("Dr. Test"))
                .andExpect(jsonPath("$[0].email").value("doctor@test.com"))
                .andExpect(jsonPath("$[0].specialization").value("Cardiology"))
                .andExpect(jsonPath("$[0].qualification").value("MBBS, MD"))
                .andExpect(jsonPath("$[0].experience").value(5))
                .andExpect(jsonPath("$[0].consultationFee").value(500.00))
                .andExpect(jsonPath("$[0].status").value("APPROVED"))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].emailVerified").value(true));
    }

    @Test
    void getDoctorsWithSearch_returnsMatchingDoctors() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getAllDoctors("Siri", null))
                .thenReturn(List.of(createDoctorResponse()));

        mockMvc.perform(get("/api/admin/doctors")
                .param("search", "Siri")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].doctorId").value(10));

        verify(adminDoctorService).getAllDoctors("Siri", null);
    }

    @Test
    void getDoctorsWithStatus_returnsFilteredDoctors() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getAllDoctors(null, DoctorStatus.APPROVED))
                .thenReturn(List.of(createDoctorResponse()));

        mockMvc.perform(get("/api/admin/doctors")
                .param("status", "APPROVED")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPROVED"));

        verify(adminDoctorService).getAllDoctors(null, DoctorStatus.APPROVED);
    }

    @Test
    void getDoctorsWithSearchAndStatus_returnsFilteredDoctors() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getAllDoctors("Cardiology", DoctorStatus.APPROVED))
                .thenReturn(List.of(createDoctorResponse()));

        mockMvc.perform(get("/api/admin/doctors")
                .param("search", "Cardiology")
                .param("status", "APPROVED")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].specialization").value("Cardiology"));

        verify(adminDoctorService).getAllDoctors("Cardiology", DoctorStatus.APPROVED);
    }

    @Test
    void getDoctorByIdWithAdminToken_returnsDetails() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getDoctorById(10L))
                .thenReturn(createDoctorResponse());

        mockMvc.perform(get("/api/admin/doctors/manage/10")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doctorId").value(10))
                .andExpect(jsonPath("$.fullName").value("Dr. Test"))
                .andExpect(jsonPath("$.email").value("doctor@test.com"))
                .andExpect(jsonPath("$.specialization").value("Cardiology"));
    }

    @Test
    void getDoctorById_whenNotFound_returns404() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getDoctorById(999L))
                .thenThrow(new ResourceNotFoundException("Doctor not found"));

        mockMvc.perform(get("/api/admin/doctors/manage/999")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Doctor not found"));
    }

    @Test
    void getDoctorById_whenInvalidId_returns400() throws Exception {

        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        when(adminDoctorService.getDoctorById(0L))
                .thenThrow(new BadRequestException("Valid doctor ID is required"));

        mockMvc.perform(get("/api/admin/doctors/manage/0")
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valid doctor ID is required"));
    }

    private AdminDoctorResponse createDoctorResponse() {

        return new AdminDoctorResponse(
                10L,
                101L,
                "Dr. Test",
                "doctor@test.com",
                "Cardiology",
                "MBBS, MD",
                5,
                new BigDecimal("500.00"),
                DoctorStatus.APPROVED,
                true,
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
}
