package com.slotsure.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.DoctorAvailabilityResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ConflictException;
import com.slotsure.exception.ForbiddenException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.DoctorAvailabilityService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DoctorAvailabilityController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, DoctorAuthorizationManager.class})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-availability-controller-test-secret-32-bytes",
        "jwt.expiration-ms=3600000"
})
class DoctorAvailabilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DoctorAvailabilityService availabilityService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void availabilityEndpointsWithoutToken_returnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/doctor/availability"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/doctor/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void availabilityEndpointsWithNonDoctorOrUnapprovedOrInactiveDoctor_returnForbidden() throws Exception {
        String patientToken = createToken(1L, "patient@slotsure.com", Role.PATIENT);
        String adminToken = createToken(2L, "admin@slotsure.com", Role.ADMIN);

        mockMvc.perform(get("/api/doctor/availability")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/doctor/availability")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        Doctor pendingDoctor = createDoctor(10L, "pending@slotsure.com", DoctorStatus.PENDING, false);
        Doctor inactiveDoctor = createDoctor(11L, "inactive@slotsure.com", DoctorStatus.APPROVED, false);
        when(doctorRepository.findWithUserByUserEmail("pending@slotsure.com"))
                .thenReturn(Optional.of(pendingDoctor));
        when(doctorRepository.findWithUserByUserEmail("inactive@slotsure.com"))
                .thenReturn(Optional.of(inactiveDoctor));

        mockMvc.perform(get("/api/doctor/availability")
                        .header("Authorization", "Bearer " + createToken(10L, "pending@slotsure.com", Role.DOCTOR)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/doctor/availability")
                        .header("Authorization", "Bearer " + createToken(11L, "inactive@slotsure.com", Role.DOCTOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void addViewUpdateAndDeleteAvailability_succeedForApprovedActiveDoctor() throws Exception {
        String email = "doctor@slotsure.com";
        Doctor approvedDoctor = createDoctor(20L, email, DoctorStatus.APPROVED, true);
        when(doctorRepository.findWithUserByUserEmail(email)).thenReturn(Optional.of(approvedDoctor));
        String doctorToken = createToken(20L, email, Role.DOCTOR);

        LocalDate date = LocalDate.now().plusDays(5);
        DoctorAvailabilityResponse created = new DoctorAvailabilityResponse(
                1L, 120L, date, LocalTime.of(9, 0), LocalTime.of(12, 0), 30, LocalDateTime.now());
        DoctorAvailabilityResponse updated = new DoctorAvailabilityResponse(
                1L, 120L, date, LocalTime.of(10, 0), LocalTime.of(13, 0), 20, LocalDateTime.now());

        when(availabilityService.addAvailability(eq(email), any())).thenReturn(created);
        when(availabilityService.getMyAvailabilities(email)).thenReturn(List.of(created));
        when(availabilityService.getMyAvailabilityByDate(email, date)).thenReturn(List.of(created));
        when(availabilityService.getMyAvailableDates(email)).thenReturn(List.of(date));
        when(availabilityService.updateAvailability(eq(email), eq(1L), any())).thenReturn(updated);
        doNothing().when(availabilityService).deleteAvailability(email, 1L);

        String createPayload = """
                {
                  "availableDate": "%s",
                  "startTime": "09:00",
                  "endTime": "12:00",
                  "slotDurationMinutes": 30
                }
                """.formatted(date);

        mockMvc.perform(post("/api/doctor/availability")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.doctorId").value(120))
                .andExpect(jsonPath("$.slotDurationMinutes").value(30));

        mockMvc.perform(get("/api/doctor/availability")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        mockMvc.perform(get("/api/doctor/availability/" + date)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableDate").value(date.toString()));

        mockMvc.perform(get("/api/doctor/availability/dates")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(date.toString()));

        String updatePayload = """
                {
                  "availableDate": "%s",
                  "startTime": "10:00",
                  "endTime": "13:00",
                  "slotDurationMinutes": 20
                }
                """.formatted(date);

        mockMvc.perform(put("/api/doctor/availability/1")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotDurationMinutes").value(20));

        mockMvc.perform(delete("/api/doctor/availability/1")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.message").value("Availability deleted successfully"));
    }

    @Test
    void validationOverlapAndCrossDoctorErrors_returnAppropriateStatusCodes() throws Exception {
        String email = "doctor@slotsure.com";
        Doctor approvedDoctor = createDoctor(20L, email, DoctorStatus.APPROVED, true);
        when(doctorRepository.findWithUserByUserEmail(email)).thenReturn(Optional.of(approvedDoctor));
        String doctorToken = createToken(20L, email, Role.DOCTOR);

        LocalDate date = LocalDate.now().plusDays(5);
        String validPayload = """
                {
                  "availableDate": "%s",
                  "startTime": "09:00",
                  "endTime": "12:00",
                  "slotDurationMinutes": 30
                }
                """.formatted(date);

        when(availabilityService.addAvailability(eq(email), any()))
                .thenThrow(new ConflictException("Availability overlaps with existing window"))
                .thenThrow(new BadRequestException("Start time must be before end time"));
        doThrow(new ForbiddenException("You are not allowed to access or modify another doctor's availability"))
                .when(availabilityService).deleteAvailability(email, 99L);

        mockMvc.perform(post("/api/doctor/availability")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Availability overlaps with existing window"));

        mockMvc.perform(post("/api/doctor/availability")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Start time must be before end time"));

        mockMvc.perform(delete("/api/doctor/availability/99")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(
                        "You are not allowed to access or modify another doctor's availability"));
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
