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
import org.springframework.security.crypto.password.PasswordEncoder;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminDoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminDoctorService adminDoctorService;

    @BeforeEach
    void setUp() {
        adminDoctorService = new AdminDoctorService(
                doctorRepository,
                userRepository,
                passwordEncoder
        );
    }

    private Doctor createDoctor(DoctorStatus status) {

        User user = new User();
        user.setId(101L);
        user.setFullName("Dr. Test");
        user.setEmail("doctor@test.com");
        user.setPassword("old-password");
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

    @Test
    void deleteDoctor_softDeletesDoctorAndDeactivatesProfile() {

        Doctor doctor = createDoctor(DoctorStatus.APPROVED);

        when(doctorRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(doctor));

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("new-encoded-password");

        adminDoctorService.deleteDoctor(10L);

        User user = doctor.getUser();

        assertThat(user.getDeletedEmail()).isEqualTo("doctor@test.com");
        assertThat(user.getEmail()).startsWith("deleted-");
        assertThat(user.getEmail()).endsWith("@slotsure.invalid");
        assertThat(user.getPassword()).isEqualTo("new-encoded-password");
        assertThat(user.isEnabled()).isFalse();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.isPhoneVerified()).isFalse();
        assertThat(user.getPhoneNumber()).isNull();
        assertThat(user.getDeletedAt()).isNotNull();

        assertThat(doctor.getId()).isEqualTo(10L);
        assertThat(doctor.isActive()).isFalse();

        verify(userRepository).save(user);
        verify(doctorRepository).save(doctor);
    }

    @Test
    void deleteDoctor_throwsBadRequest_whenAlreadyDeleted() {

        Doctor doctor = createDoctor(DoctorStatus.APPROVED);
        doctor.getUser().setDeletedAt(
                LocalDateTime.of(2026, 12, 31, 10, 0));

        when(doctorRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(doctor));

        assertThatThrownBy(() -> adminDoctorService.deleteDoctor(10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been deleted");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deleteDoctor_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminDoctorService.deleteDoctor(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid doctor ID is required");

        verify(doctorRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void deleteDoctor_throwsNotFound_whenDoctorDoesNotExist() {

        when(doctorRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminDoctorService.deleteDoctor(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Doctor not found");

        verify(userRepository, never()).save(any(User.class));
    }
}
