package com.slotsure.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.repository.DoctorRepository;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = DoctorAuthorizationTest.TestDoctorController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        DoctorAuthorizationManager.class, DoctorAuthorizationTest.TestDoctorController.class})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-doctor-auth-test-secret-key-32-bytes",
        "jwt.expiration-ms=3600000"
})
class DoctorAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @RestController
    static class TestDoctorController {

        @GetMapping("/api/doctor/test-dashboard")
        public Map<String, String> dashboard(Authentication authentication) {
            return Map.of("doctorEmail", authentication.getName());
        }
    }

    @Test
    void doctorEndpointWithoutToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/doctor/test-dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void doctorEndpointWithPatientOrAdminToken_returnsForbidden() throws Exception {
        String patientToken = createToken(1L, "patient@slotsure.com", Role.PATIENT);
        String adminToken = createToken(2L, "admin@slotsure.com", Role.ADMIN);

        mockMvc.perform(get("/api/doctor/test-dashboard")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/doctor/test-dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorEndpointWithPendingOrRejectedDoctor_returnsForbidden() throws Exception {
        Doctor pendingDoctor = createDoctor(10L, "pending@slotsure.com", DoctorStatus.PENDING, false);
        Doctor rejectedDoctor = createDoctor(11L, "rejected@slotsure.com", DoctorStatus.REJECTED, false);

        when(doctorRepository.findWithUserByUserEmail("pending@slotsure.com"))
                .thenReturn(Optional.of(pendingDoctor));
        when(doctorRepository.findWithUserByUserEmail("rejected@slotsure.com"))
                .thenReturn(Optional.of(rejectedDoctor));

        String pendingToken = createToken(10L, "pending@slotsure.com", Role.DOCTOR);
        String rejectedToken = createToken(11L, "rejected@slotsure.com", Role.DOCTOR);

        mockMvc.perform(get("/api/doctor/test-dashboard")
                        .header("Authorization", "Bearer " + pendingToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/doctor/test-dashboard")
                        .header("Authorization", "Bearer " + rejectedToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorEndpointWithApprovedActiveDoctor_returnsOk() throws Exception {
        Doctor approvedDoctor = createDoctor(12L, "approved@slotsure.com", DoctorStatus.APPROVED, true);

        when(doctorRepository.findWithUserByUserEmail("approved@slotsure.com"))
                .thenReturn(Optional.of(approvedDoctor));

        String approvedToken = createToken(12L, "approved@slotsure.com", Role.DOCTOR);

        mockMvc.perform(get("/api/doctor/test-dashboard")
                        .header("Authorization", "Bearer " + approvedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doctorEmail").value("approved@slotsure.com"));
    }

    private String createToken(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        return jwtService.generateToken(user);
    }

    private Doctor createDoctor(Long userId, String email, DoctorStatus status, boolean active) {
        User user = new User();
        user.setId(userId);
        user.setEmail(email);
        user.setRole(Role.DOCTOR);
        user.setEnabled(true);

        Doctor doctor = new Doctor();
        doctor.setId(userId + 100);
        doctor.setUser(user);
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctor;
    }
}
