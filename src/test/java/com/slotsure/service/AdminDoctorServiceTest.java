
package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;

@ExtendWith(MockitoExtension.class)
class AdminDoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    private AdminDoctorService adminDoctorService;

    @BeforeEach
    void setUp() {
        adminDoctorService = new AdminDoctorService(doctorRepository);
    }

    private Doctor createDoctor(DoctorStatus status) {

        User user = new User();
        user.setId(101L);
        user.setFullName("Dr. Test");
        user.setEmail("doctor@test.com");
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setCreatedAt(LocalDateTime.of(2026, 12, 1, 10, 0));

        Doctor doctor = new Doctor();
        doctor.setId(10L);
        doctor.setUser(user);
        doctor.setSpecialization("Cardiology");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(5);
        doctor.setConsultationFee(new BigDecimal("500.00"));
        doctor.setStatus(status);
        doctor.setActive(status == DoctorStatus.APPROVED);

        return doctor;
    }

    @Test
    void getAllDoctors_returnsAllDoctors() {

        Doctor doctor = createDoctor(DoctorStatus.APPROVED);

        when(doctorRepository.findAllWithUser())
                .thenReturn(List.of(doctor));

        List<AdminDoctorResponse> response =
                adminDoctorService.getAllDoctors(null, null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getDoctorId()).isEqualTo(10L);
        assertThat(response.get(0).getUserId()).isEqualTo(101L);
        assertThat(response.get(0).getFullName()).isEqualTo("Dr. Test");
        assertThat(response.get(0).getEmail()).isEqualTo("doctor@test.com");
        assertThat(response.get(0).getSpecialization()).isEqualTo("Cardiology");
        assertThat(response.get(0).getQualification()).isEqualTo("MBBS, MD");
        assertThat(response.get(0).getExperience()).isEqualTo(5);
        assertThat(response.get(0).getConsultationFee())
                .isEqualByComparingTo("500.00");
        assertThat(response.get(0).getStatus())
                .isEqualTo(DoctorStatus.APPROVED);
        assertThat(response.get(0).isActive()).isTrue();
        assertThat(response.get(0).isEnabled()).isTrue();
        assertThat(response.get(0).isEmailVerified()).isTrue();

        verify(doctorRepository).findAllWithUser();
    }

    @Test
    void getAllDoctors_withBlankSearch_returnsAllDoctors() {

        when(doctorRepository.findAllWithUser())
                .thenReturn(List.of(createDoctor(DoctorStatus.PENDING)));

        List<AdminDoctorResponse> response =
                adminDoctorService.getAllDoctors("   ", null);

        assertThat(response).hasSize(1);
        verify(doctorRepository).findAllWithUser();
        verify(doctorRepository, never()).searchDoctors(anyString());
    }

    @Test
    void getAllDoctors_withSearch_returnsMatchingDoctors() {

        when(doctorRepository.searchDoctors("Cardiology"))
                .thenReturn(List.of(createDoctor(DoctorStatus.APPROVED)));

        List<AdminDoctorResponse> response =
                adminDoctorService.getAllDoctors(" Cardiology ", null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getSpecialization())
                .isEqualTo("Cardiology");

        verify(doctorRepository).searchDoctors("Cardiology");
    }

    @Test
    void getAllDoctors_filtersByStatus() {

        when(doctorRepository.findAllWithUserByStatus(DoctorStatus.PENDING))
                .thenReturn(List.of(createDoctor(DoctorStatus.PENDING)));

        List<AdminDoctorResponse> response =
                adminDoctorService.getAllDoctors(null, DoctorStatus.PENDING);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getStatus())
                .isEqualTo(DoctorStatus.PENDING);

        verify(doctorRepository)
                .findAllWithUserByStatus(DoctorStatus.PENDING);
    }

    @Test
    void getAllDoctors_filtersSearchResultsByStatus() {

        when(doctorRepository.searchDoctors("Test"))
                .thenReturn(List.of(
                        createDoctor(DoctorStatus.APPROVED),
                        createDoctor(DoctorStatus.PENDING)));

        List<AdminDoctorResponse> response =
                adminDoctorService.getAllDoctors("Test", DoctorStatus.PENDING);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getStatus())
                .isEqualTo(DoctorStatus.PENDING);

        verify(doctorRepository).searchDoctors("Test");
    }

    @Test
    void getDoctorById_returnsDoctorDetails() {

        Doctor doctor = createDoctor(DoctorStatus.APPROVED);

        when(doctorRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(doctor));

        AdminDoctorResponse response =
                adminDoctorService.getDoctorById(10L);

        assertThat(response.getDoctorId()).isEqualTo(10L);
        assertThat(response.getFullName()).isEqualTo("Dr. Test");
        assertThat(response.getEmail()).isEqualTo("doctor@test.com");
        assertThat(response.getSpecialization()).isEqualTo("Cardiology");
    }

    @Test
    void getDoctorById_throwsNotFound_whenDoctorDoesNotExist() {

        when(doctorRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminDoctorService.getDoctorById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    @Test
    void getDoctorById_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminDoctorService.getDoctorById(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid doctor ID is required");

        verify(doctorRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void getDoctorById_throwsBadRequest_whenIdIsNegative() {

        assertThatThrownBy(() -> adminDoctorService.getDoctorById(-1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid doctor ID is required");

        verify(doctorRepository, never()).findByIdWithUser(anyLong());
    }
}
