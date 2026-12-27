
package com.slotsure.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.AvailableTimeSlotResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.GlobalExceptionHandler;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.PublicDoctorAvailabilityService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PublicDoctorAvailabilityController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        DoctorAuthorizationManager.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-availability-controller-test-secret-32-bytes",
        "jwt.expiration-ms=3600000"
})
class PublicDoctorAvailabilityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublicDoctorAvailabilityService availabilityService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void getAvailableDatesWithoutToken_returnsSuccess() throws Exception {

        LocalDate date = LocalDate.of(2026, 12, 30);

        when(availabilityService.getAvailableDates(1L))
                .thenReturn(List.of(date));

        mockMvc.perform(get("/api/doctors/1/availability/dates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("2026-12-30"));
    }

    @Test
    void getAvailableSlotsWithoutToken_returnsSuccess() throws Exception {

        LocalDate date = LocalDate.of(2026, 12, 30);

        AvailableTimeSlotResponse slot =
                new AvailableTimeSlotResponse(
                        LocalTime.of(9, 0),
                        LocalTime.of(9, 30));

        when(availabilityService.getAvailableSlots(1L, date))
                .thenReturn(List.of(slot));

        mockMvc.perform(get(
                        "/api/doctors/1/availability/2026-12-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].startTime").value("09:00:00"))
                .andExpect(jsonPath("$[0].endTime").value("09:30:00"));
    }

    @Test
    void getAvailableSlotsWithInvalidDate_returnsBadRequest() throws Exception {

        mockMvc.perform(get(
                        "/api/doctors/1/availability/invalid-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid date format. Use yyyy-MM-dd"));
    }

    @Test
    void getAvailableSlotsWithPastDate_returnsBadRequest() throws Exception {

        LocalDate pastDate = LocalDate.now().minusDays(1);

        when(availabilityService.getAvailableSlots(1L, pastDate))
                .thenThrow(new BadRequestException(
                        "Past dates are not allowed"));

        mockMvc.perform(get(
                        "/api/doctors/1/availability/" + pastDate))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Past dates are not allowed"));
    }

    @Test
    void getAvailableDatesForInvalidDoctor_returnsNotFound() throws Exception {

        when(availabilityService.getAvailableDates(999L))
                .thenThrow(new ResourceNotFoundException(
                        "Doctor not found with id: 999"));

        mockMvc.perform(get("/api/doctors/999/availability/dates"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Doctor not found with id: 999"));
    }
}
