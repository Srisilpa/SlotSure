package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.slotsure.dto.DoctorProfileResponse;
import com.slotsure.dto.DoctorProfileUpdateRequest;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;

@ExtendWith(MockitoExtension.class)
class DoctorProfileServiceTest {

    private static final String DOCTOR_EMAIL = "doctor@slotsure.com";

    @Mock
    private DoctorRepository doctorRepository;

    private DoctorProfileService doctorProfileService;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        doctorProfileService = new DoctorProfileService(doctorRepository);

        User user = new User();
        user.setId(101L);
        user.setFullName("Dr. Test Kumar");
        user.setEmail(DOCTOR_EMAIL);
        user.setRole(Role.DOCTOR);
        user.setEnabled(true);

        doctor = new Doctor();
        doctor.setId(10L);
        doctor.setUser(user);
        doctor.setSpecialization("Cardiology");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(5);
        doctor.setConsultationFee(new BigDecimal("500.00"));
        doctor.setStatus(DoctorStatus.APPROVED);
        doctor.setActive(true);

        setDoctorAuthentication();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setDoctorAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        DOCTOR_EMAIL,
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))
                )
        );
    }

    @Test
    void getMyProfile_returnsAuthenticatedDoctorsProfile() {

        when(doctorRepository.findWithUserByUserEmail(DOCTOR_EMAIL))
                .thenReturn(Optional.of(doctor));

        DoctorProfileResponse response =
                doctorProfileService.getMyProfile();

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getFullName()).isEqualTo("Dr. Test Kumar");
        assertThat(response.getEmail()).isEqualTo(DOCTOR_EMAIL);
        assertThat(response.getSpecialization()).isEqualTo("Cardiology");
        assertThat(response.getQualification()).isEqualTo("MBBS, MD");
        assertThat(response.getExperience()).isEqualTo(5);
        assertThat(response.getConsultationFee())
                .isEqualByComparingTo("500.00");
        assertThat(response.getStatus()).isEqualTo(DoctorStatus.APPROVED);
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void updateMyProfile_updatesDoctorDetails() {

        DoctorProfileUpdateRequest request =
                new DoctorProfileUpdateRequest();

        request.setFullName("Dr. Updated Kumar");
        request.setSpecialization("Neurology");
        request.setQualification("MBBS, DM");
        request.setExperience(8);
        request.setConsultationFee(new BigDecimal("750.00"));

        when(doctorRepository.findWithUserByUserEmail(DOCTOR_EMAIL))
                .thenReturn(Optional.of(doctor));

        when(doctorRepository.save(doctor)).thenReturn(doctor);

        DoctorProfileResponse response =
                doctorProfileService.updateMyProfile(request);

        assertThat(doctor.getUser().getFullName())
                .isEqualTo("Dr. Updated Kumar");
        assertThat(doctor.getSpecialization()).isEqualTo("Neurology");
        assertThat(doctor.getQualification()).isEqualTo("MBBS, DM");
        assertThat(doctor.getExperience()).isEqualTo(8);
        assertThat(doctor.getConsultationFee())
                .isEqualByComparingTo("750.00");

        assertThat(response.getFullName()).isEqualTo("Dr. Updated Kumar");
        assertThat(response.getSpecialization()).isEqualTo("Neurology");
        assertThat(response.getConsultationFee())
                .isEqualByComparingTo("750.00");

        verify(doctorRepository).save(doctor);
    }

    @Test
    void getMyProfile_throwsAccessDenied_whenUserIsNotDoctor() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "patient@slotsure.com",
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_PATIENT"))
                )
        );

        assertThatThrownBy(() -> doctorProfileService.getMyProfile())
                .isInstanceOf(AccessDeniedException.class);

        verify(doctorRepository, never()).findWithUserByUserEmail(any());
    }

    @Test
    void getMyProfile_throwsAccessDenied_whenUserIsNotAuthenticated() {

        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> doctorProfileService.getMyProfile())
                .isInstanceOf(AccessDeniedException.class);

        verify(doctorRepository, never()).findWithUserByUserEmail(any());
    }

    @Test
    void getMyProfile_throwsResourceNotFound_whenDoctorProfileDoesNotExist() {

        when(doctorRepository.findWithUserByUserEmail(DOCTOR_EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorProfileService.getMyProfile())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Doctor profile not found");
    }
}