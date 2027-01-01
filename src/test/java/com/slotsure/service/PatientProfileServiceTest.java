package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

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
import org.springframework.security.crypto.password.PasswordEncoder;

import com.slotsure.entity.Patient;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PatientProfileServiceTest {

    private static final String PATIENT_EMAIL = "patient@slotsure.com";

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private PatientProfileService patientProfileService;
    private Patient patient;

    @BeforeEach
    void setUp() {

        patientProfileService = new PatientProfileService(
                patientRepository,
                userRepository,
                passwordEncoder
        );

        User user = new User();
        user.setId(101L);
        user.setFullName("Test Patient");
        user.setEmail(PATIENT_EMAIL);
        user.setPassword("encoded-password");
        user.setRole(Role.PATIENT);
        user.setEnabled(true);

        patient = new Patient();
        patient.setId(10L);
        patient.setUser(user);
        patient.setPhoneNumber("9876543210");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        PATIENT_EMAIL,
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_PATIENT"))
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyProfile_returnsAuthenticatedPatientsProfile() {

        when(patientRepository.findByUserEmail(PATIENT_EMAIL))
                .thenReturn(Optional.of(patient));

        var response = patientProfileService.getMyProfile();

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getFullName()).isEqualTo("Test Patient");
        assertThat(response.getEmail()).isEqualTo(PATIENT_EMAIL);
        assertThat(response.getPhoneNumber()).isEqualTo("9876543210");
    }

    @Test
    void updateMyProfile_updatesNameAndPhoneNumber() {

        com.slotsure.dto.PatientProfileUpdateRequest request =
                new com.slotsure.dto.PatientProfileUpdateRequest();

        request.setFullName("Updated Patient");
        request.setPhoneNumber("9123456789");

        when(patientRepository.findByUserEmail(PATIENT_EMAIL))
                .thenReturn(Optional.of(patient));

        when(patientRepository.save(patient)).thenReturn(patient);

        var response = patientProfileService.updateMyProfile(request);

        assertThat(patient.getUser().getFullName())
                .isEqualTo("Updated Patient");
        assertThat(patient.getPhoneNumber()).isEqualTo("9123456789");
        assertThat(response.getFullName()).isEqualTo("Updated Patient");
        assertThat(response.getPhoneNumber()).isEqualTo("9123456789");

        verify(patientRepository).save(patient);
    }

    @Test
    void deleteMyAccount_softDeletesPatientAndPreservesProfile() {

        when(patientRepository.findByUserEmail(PATIENT_EMAIL))
                .thenReturn(Optional.of(patient));
        when(passwordEncoder.matches("correct-password", "encoded-password"))
                .thenReturn(true);
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("new-encoded-password");

        patientProfileService.deleteMyAccount("correct-password");

        assertThat(patient.getUser().getEmail())
                .endsWith("@slotsure.invalid");
        assertThat(patient.getUser().getEmail())
                .isNotEqualTo(PATIENT_EMAIL);
        assertThat(patient.getUser().getPassword())
                .isEqualTo("new-encoded-password");
        assertThat(patient.getUser().isEnabled()).isFalse();
        assertThat(patient.getUser().isEmailVerified()).isFalse();
        assertThat(patient.getUser().isPhoneVerified()).isFalse();
        assertThat(patient.getUser().getDeletedAt()).isNotNull();

        assertThat(patient.getPhoneNumber()).isNull();
        assertThat(patient.getId()).isEqualTo(10L);
        assertThat(patient.getUser().getFullName()).isEqualTo("Test Patient");

        verify(userRepository).save(patient.getUser());
        verify(patientRepository).save(patient);
    }

    @Test
    void deleteMyAccount_throwsBadRequest_whenPasswordIsIncorrect() {

        when(patientRepository.findByUserEmail(PATIENT_EMAIL))
                .thenReturn(Optional.of(patient));
        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        assertThatThrownBy(() ->
                patientProfileService.deleteMyAccount("wrong-password"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Incorrect password");

        assertThat(patient.getUser().getEmail()).isEqualTo(PATIENT_EMAIL);

        verify(userRepository, never()).save(any());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void getMyProfile_throwsAccessDenied_whenUserIsNotPatient() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "doctor@slotsure.com",
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))
                )
        );

        assertThatThrownBy(() -> patientProfileService.getMyProfile())
                .isInstanceOf(AccessDeniedException.class);

        verify(patientRepository, never()).findByUserEmail(any());
    }

    @Test
    void getMyProfile_throwsAccessDenied_whenUserIsNotAuthenticated() {

        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> patientProfileService.getMyProfile())
                .isInstanceOf(AccessDeniedException.class);

        verify(patientRepository, never()).findByUserEmail(any());
    }

    @Test
    void getMyProfile_throwsResourceNotFound_whenPatientProfileDoesNotExist() {

        when(patientRepository.findByUserEmail(PATIENT_EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> patientProfileService.getMyProfile())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient profile not found");
    }
}
