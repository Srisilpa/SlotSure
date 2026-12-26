package com.slotsure.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.DoctorResponse;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.DoctorService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DoctorController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, DoctorAuthorizationManager.class})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-public-doctors-test-secret-key-32-bytes",
        "jwt.expiration-ms=3600000"
})
class DoctorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DoctorService doctorService;

    @MockitoBean
    private DoctorRepository doctorRepository;

    @Test
    void getAllDoctorsWithoutJwt_returnsOkWithPublicDoctorFields() throws Exception {
        DoctorResponse doctor = new DoctorResponse(
                1L, "Dr. Asha Rao", "Cardiology", "MBBS, MD", 8, new BigDecimal("750.00"));
        when(doctorService.getAllApprovedDoctors()).thenReturn(List.of(doctor));

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Dr. Asha Rao"))
                .andExpect(jsonPath("$[0].specialization").value("Cardiology"))
                .andExpect(jsonPath("$[0].qualification").value("MBBS, MD"))
                .andExpect(jsonPath("$[0].experience").value(8))
                .andExpect(jsonPath("$[0].consultationFee").value(750.00))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].status").doesNotExist())
                .andExpect(jsonPath("$[0].active").doesNotExist());
    }

    @Test
    void getAllDoctorsWithoutJwt_returnsEmptyArrayWhenNoneAvailable() throws Exception {
        when(doctorService.getAllApprovedDoctors()).thenReturn(List.of());

        mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void searchDoctorsBySpecializationWithoutJwt_returnsMatchingDoctors() throws Exception {
        DoctorResponse doctor = new DoctorResponse(
                1L, "Dr. Asha Rao", "Cardiology", "MBBS, MD", 8, new BigDecimal("750.00"));
        when(doctorService.searchDoctorsBySpecialization("Cardiology")).thenReturn(List.of(doctor));

        mockMvc.perform(get("/api/doctors").param("specialization", "Cardiology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Dr. Asha Rao"))
                .andExpect(jsonPath("$[0].specialization").value("Cardiology"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].status").doesNotExist())
                .andExpect(jsonPath("$[0].active").doesNotExist());

        verify(doctorService).searchDoctorsBySpecialization("Cardiology");
        verify(doctorService, never()).getAllApprovedDoctors();
    }

    @Test
    void searchDoctorsBySpecializationWithoutJwt_returnsEmptyArrayWhenNoMatch() throws Exception {
        when(doctorService.searchDoctorsBySpecialization("Neurology")).thenReturn(List.of());

        mockMvc.perform(get("/api/doctors").param("specialization", "Neurology"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void searchDoctorsWithBlankSpecializationWithoutJwt_returnsEmptyArrayWithoutListingAll() throws Exception {
        when(doctorService.searchDoctorsBySpecialization("   ")).thenReturn(List.of());

        mockMvc.perform(get("/api/doctors").param("specialization", "   "))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(doctorService).searchDoctorsBySpecialization("   ");
        verify(doctorService, never()).getAllApprovedDoctors();
    }

    @Test
    void getDoctorByIdWithoutJwt_returnsOkWithPublicDoctorFields() throws Exception {
        DoctorResponse doctor = new DoctorResponse(
                1L, "Dr. Test Kumar", "Cardiology", "MBBS, MD", 5, new BigDecimal("500.00"));
        when(doctorService.getApprovedDoctorById(1L)).thenReturn(doctor);

        mockMvc.perform(get("/api/doctors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Dr. Test Kumar"))
                .andExpect(jsonPath("$.specialization").value("Cardiology"))
                .andExpect(jsonPath("$.qualification").value("MBBS, MD"))
                .andExpect(jsonPath("$.experience").value(5))
                .andExpect(jsonPath("$.consultationFee").value(500.00))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.status").doesNotExist())
                .andExpect(jsonPath("$.active").doesNotExist());
    }

    @Test
    void getDoctorByIdWithoutJwt_returnsNotFoundWhenDoctorMissingOrIneligible() throws Exception {
        when(doctorService.getApprovedDoctorById(999L))
                .thenThrow(new ResourceNotFoundException("Doctor not found with id: 999"));

        mockMvc.perform(get("/api/doctors/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Doctor not found with id: 999"));
    }
}
