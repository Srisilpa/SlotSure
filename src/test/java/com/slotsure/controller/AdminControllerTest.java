package com.slotsure.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.DoctorApplicationResponse;
import com.slotsure.dto.DoctorStatusUpdateResponse;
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
import com.slotsure.service.AdminService;
import com.slotsure.dto.AdminDashboardResponse;
import com.slotsure.service.AdminDashboardService;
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

@WebMvcTest(AdminController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, DoctorAuthorizationManager.class})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-admin-controller-test-secret-key-32-bytes",
        "jwt.expiration-ms=3600000"
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdminService adminService;
    @MockitoBean
    private AdminDashboardService adminDashboardService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void adminEndpointsWithoutToken_returnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/doctors/pending"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/admin/doctors/10/approve"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointsWithNonAdminToken_returnForbidden() throws Exception {
        String patientToken = createToken(1L, "patient@slotsure.com", Role.PATIENT);
        String doctorToken = createToken(2L, "doctor@slotsure.com", Role.DOCTOR);

        mockMvc.perform(get("/api/admin/doctors/pending")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/admin/doctors/10/approve")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getPendingDoctorsWithAdminToken_returnsOk() throws Exception {
        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);
        DoctorApplicationResponse doctor = new DoctorApplicationResponse(
                10L, 2L, "Dr. Asha Rao", "asha@slotsure.com",
                "Cardiology", "MBBS, MD", 7, new BigDecimal("600.00"),
                DoctorStatus.PENDING, false, LocalDateTime.now());

        when(adminService.getPendingDoctors()).thenReturn(List.of(doctor));

        mockMvc.perform(get("/api/admin/doctors/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].doctorId").value(10))
                .andExpect(jsonPath("$[0].email").value("asha@slotsure.com"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void getDoctorApplicationWithAdminToken_returnsDetailsOrNotFound() throws Exception {
        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);
        DoctorApplicationResponse doctor = new DoctorApplicationResponse(
                10L, 2L, "Dr. Asha Rao", "asha@slotsure.com",
                "Cardiology", "MBBS, MD", 7, new BigDecimal("600.00"),
                DoctorStatus.PENDING, false, LocalDateTime.now());

        when(adminService.getDoctorApplication(10L)).thenReturn(doctor);
        when(adminService.getDoctorApplication(404L))
                .thenThrow(new ResourceNotFoundException("Doctor not found with id: 404"));

        mockMvc.perform(get("/api/admin/doctors/10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doctorId").value(10))
                .andExpect(jsonPath("$.specialization").value("Cardiology"));

        mockMvc.perform(get("/api/admin/doctors/404")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Doctor not found with id: 404"));
    }

    @Test
    void approveAndRejectDoctorWithAdminToken_returnUpdatedStatus() throws Exception {
        String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

        DoctorStatusUpdateResponse approved = new DoctorStatusUpdateResponse(
                10L, 2L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.APPROVED, true, "Doctor application approved successfully");
        DoctorStatusUpdateResponse rejected = new DoctorStatusUpdateResponse(
                11L, 3L, "Dr. Kabir", "kabir@slotsure.com",
                DoctorStatus.REJECTED, false, "Doctor application rejected");

        when(adminService.approveDoctor(10L)).thenReturn(approved);
        when(adminService.rejectDoctor(11L)).thenReturn(rejected);
        when(adminService.approveDoctor(12L))
                .thenThrow(new BadRequestException("Only PENDING doctor applications can be updated. Current status: APPROVED"));

        mockMvc.perform(patch("/api/admin/doctors/10/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(patch("/api/admin/doctors/11/reject")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(patch("/api/admin/doctors/12/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Only PENDING doctor applications can be updated. Current status: APPROVED"));
    }

    private String createToken(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        return jwtService.generateToken(user);
    }
}
