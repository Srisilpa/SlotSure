package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.slotsure.dto.AdminPatientResponse;
import com.slotsure.entity.Patient;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminPatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminPatientService adminPatientService;
    private Patient patient;

    @BeforeEach
    void setUp() {

        adminPatientService = new AdminPatientService(
                patientRepository,
                userRepository,
                passwordEncoder
        );

        User user = new User();
        user.setId(101L);
        user.setFullName("Test Patient");
        user.setEmail("patient@test.com");
        user.setPassword("old-password");
        user.setEnabled(true);
        user.setEmailVerified(true);
        user.setCreatedAt(LocalDateTime.of(2026, 12, 1, 10, 0));

        patient = new Patient();
        patient.setId(10L);
        patient.setUser(user);
        patient.setPhoneNumber("9876543210");
    }

    @Test
    void getAllPatients_returnsAllPatients() {

        when(patientRepository.findAllWithUser())
                .thenReturn(List.of(patient));

        List<AdminPatientResponse> response =
                adminPatientService.getAllPatients(null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getPatientId()).isEqualTo(10L);
        assertThat(response.get(0).getUserId()).isEqualTo(101L);
        assertThat(response.get(0).getFullName()).isEqualTo("Test Patient");
        assertThat(response.get(0).getEmail()).isEqualTo("patient@test.com");
        assertThat(response.get(0).getPhoneNumber()).isEqualTo("9876543210");
        assertThat(response.get(0).isEnabled()).isTrue();
        assertThat(response.get(0).isEmailVerified()).isTrue();

        verify(patientRepository).findAllWithUser();
    }

    @Test
    void getAllPatients_withBlankSearch_returnsAllPatients() {

        when(patientRepository.findAllWithUser())
                .thenReturn(List.of(patient));

        List<AdminPatientResponse> response =
                adminPatientService.getAllPatients("   ");

        assertThat(response).hasSize(1);
        verify(patientRepository).findAllWithUser();
        verify(patientRepository, never()).searchPatients(anyString());
    }

    @Test
    void getAllPatients_withSearch_returnsMatchingPatients() {

        when(patientRepository.searchPatients("Test"))
                .thenReturn(List.of(patient));

        List<AdminPatientResponse> response =
                adminPatientService.getAllPatients(" Test ");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getFullName()).isEqualTo("Test Patient");

        verify(patientRepository).searchPatients("Test");
    }

    @Test
    void getPatientById_returnsPatientDetails() {

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        AdminPatientResponse response =
                adminPatientService.getPatientById(10L);

        assertThat(response.getPatientId()).isEqualTo(10L);
        assertThat(response.getFullName()).isEqualTo("Test Patient");
        assertThat(response.getEmail()).isEqualTo("patient@test.com");
    }

    @Test
    void getPatientById_throwsNotFound_whenPatientDoesNotExist() {

        when(patientRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminPatientService.getPatientById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient not found");
    }

    @Test
    void getPatientById_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminPatientService.getPatientById(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid patient ID is required");

        verify(patientRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void getPatientById_throwsBadRequest_whenIdIsNegative() {

        assertThatThrownBy(() -> adminPatientService.getPatientById(-1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid patient ID is required");

        verify(patientRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void enablePatient_throwsBadRequest_whenPatientIsDeleted() {

        patient.getUser().setEnabled(false);
        patient.getUser().setDeletedAt(
                LocalDateTime.of(2026, 12, 31, 10, 0));

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        assertThatThrownBy(() -> adminPatientService.enablePatient(10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining(
                        "Deleted patient accounts cannot be re-enabled");

        assertThat(patient.getUser().isEnabled()).isFalse();
    }

    @Test
    void disablePatient_disablesEnabledPatient() {

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        AdminPatientResponse response =
                adminPatientService.disablePatient(10L);

        assertThat(patient.getUser().isEnabled()).isFalse();
        assertThat(response.isEnabled()).isFalse();
        assertThat(response.getPatientId()).isEqualTo(10L);

        verify(patientRepository).findByIdWithUser(10L);
    }

    @Test
    void disablePatient_whenAlreadyDisabled_remainsDisabled() {

        patient.getUser().setEnabled(false);

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        AdminPatientResponse response =
                adminPatientService.disablePatient(10L);

        assertThat(response.isEnabled()).isFalse();
    }

    @Test
    void disablePatient_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminPatientService.disablePatient(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid patient ID is required");

        verify(patientRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void disablePatient_throwsNotFound_whenPatientDoesNotExist() {

        when(patientRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminPatientService.disablePatient(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient not found");
    }

    @Test
    void enablePatient_enablesDisabledPatient() {

        patient.getUser().setEnabled(false);

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        AdminPatientResponse response =
                adminPatientService.enablePatient(10L);

        assertThat(patient.getUser().isEnabled()).isTrue();
        assertThat(response.isEnabled()).isTrue();
        assertThat(response.getPatientId()).isEqualTo(10L);

        verify(patientRepository).findByIdWithUser(10L);
    }

    @Test
    void enablePatient_whenAlreadyEnabled_remainsEnabled() {

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        AdminPatientResponse response =
                adminPatientService.enablePatient(10L);

        assertThat(response.isEnabled()).isTrue();
    }

    @Test
    void enablePatient_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminPatientService.enablePatient(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid patient ID is required");

        verify(patientRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void enablePatient_throwsNotFound_whenPatientDoesNotExist() {

        when(patientRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminPatientService.enablePatient(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient not found");
    }

    @Test
    void deletePatient_softDeletesPatientAndPreservesProfile() {

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("new-encoded-password");

        adminPatientService.deletePatient(10L);

        User user = patient.getUser();

        assertThat(user.getDeletedEmail()).isEqualTo("patient@test.com");
        assertThat(user.getEmail()).startsWith("deleted-");
        assertThat(user.getEmail()).endsWith("@slotsure.invalid");
        assertThat(user.getPassword()).isEqualTo("new-encoded-password");
        assertThat(user.isEnabled()).isFalse();
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.isPhoneVerified()).isFalse();
        assertThat(user.getPhoneNumber()).isNull();
        assertThat(user.getDeletedAt()).isNotNull();

        assertThat(patient.getId()).isEqualTo(10L);
        assertThat(patient.getPhoneNumber()).isNull();

        verify(userRepository).save(user);
        verify(patientRepository).save(patient);
    }

    @Test
    void deletePatient_throwsBadRequest_whenAlreadyDeleted() {

        patient.getUser().setDeletedAt(
                LocalDateTime.of(2026, 12, 31, 10, 0));

        when(patientRepository.findByIdWithUser(10L))
                .thenReturn(Optional.of(patient));

        assertThatThrownBy(() -> adminPatientService.deletePatient(10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been deleted");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deletePatient_throwsBadRequest_whenIdIsZero() {

        assertThatThrownBy(() -> adminPatientService.deletePatient(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid patient ID is required");

        verify(patientRepository, never()).findByIdWithUser(anyLong());
    }

    @Test
    void deletePatient_throwsNotFound_whenPatientDoesNotExist() {

        when(patientRepository.findByIdWithUser(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminPatientService.deletePatient(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient not found");

        verify(userRepository, never()).save(any(User.class));
    }
}
