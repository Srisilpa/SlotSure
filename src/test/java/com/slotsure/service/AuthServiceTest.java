package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.dto.RegisterRequest;
import com.slotsure.dto.RegisterResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Patient;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.DuplicateEmailException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private DoctorRepository doctorRepository;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, patientRepository, doctorRepository, passwordEncoder);
    }

    @Test
    void registerPatient_savesUserWithEncodedPasswordAndPatientProfile() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Anita Sharma");
        request.setEmail("Anita@Example.com");
        request.setPassword("secret123");
        request.setRole(Role.PATIENT);
        request.setPhoneNumber("9876543210");

        when(userRepository.existsByEmail("anita@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            patient.setId(10L);
            return patient;
        });

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getEmail()).isEqualTo("anita@example.com");
        assertThat(savedUser.getPassword()).isNotEqualTo("secret123");
        assertThat(passwordEncoder.matches("secret123", savedUser.getPassword())).isTrue();
        assertThat(savedUser.getRole()).isEqualTo(Role.PATIENT);

        verify(patientRepository).save(any(Patient.class));
        verify(doctorRepository, never()).save(any(Doctor.class));

        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getProfileId()).isEqualTo(10L);
        assertThat(response.getRole()).isEqualTo(Role.PATIENT);
    }

    @Test
    void registerDoctor_savesUserWithEncodedPasswordAndDoctorProfile() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Dr. Vikram Rao");
        request.setEmail("vikram@example.com");
        request.setPassword("doctorPass1");
        request.setRole(Role.DOCTOR);
        request.setSpecialization("Cardiology");
        request.setQualification("MBBS, MD");
        request.setExperience(8);
        request.setConsultationFee(new BigDecimal("750.00"));

        when(userRepository.existsByEmail("vikram@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(2L);
            return user;
        });
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> {
            Doctor doctor = invocation.getArgument(0);
            doctor.setId(20L);
            return doctor;
        });

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<Doctor> doctorCaptor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctorRepository).save(doctorCaptor.capture());
        verify(patientRepository, never()).save(any(Patient.class));

        Doctor savedDoctor = doctorCaptor.getValue();
        assertThat(savedDoctor.getStatus()).isEqualTo(DoctorStatus.PENDING);
        assertThat(savedDoctor.isActive()).isFalse();

        assertThat(response.getUserId()).isEqualTo(2L);
        assertThat(response.getProfileId()).isEqualTo(20L);
        assertThat(response.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(response.getMessage()).isEqualTo("Doctor registered successfully. Pending admin approval");
    }

    @Test
    void register_throwsDuplicateEmailException_whenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Existing User");
        request.setEmail("taken@example.com");
        request.setPassword("secret123");
        request.setRole(Role.PATIENT);
        request.setPhoneNumber("9876543210");

        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("taken@example.com");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_throwsBadRequestException_whenRoleIsAdmin() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Admin Attempt");
        request.setEmail("admin@example.com");
        request.setPassword("secret123");
        request.setRole(Role.ADMIN);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("ADMIN");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_throwsBadRequestException_whenPatientPhoneMissing() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Anita Sharma");
        request.setEmail("anita@example.com");
        request.setPassword("secret123");
        request.setRole(Role.PATIENT);

        when(userRepository.existsByEmail("anita@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .satisfies(ex -> {
                    BadRequestException badRequest = (BadRequestException) ex;
                    assertThat(badRequest.getFieldErrors()).containsKey("phoneNumber");
                });
    }

    @Test
    void register_throwsBadRequestException_whenDoctorFieldsMissing() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Dr. Vikram Rao");
        request.setEmail("vikram@example.com");
        request.setPassword("doctorPass1");
        request.setRole(Role.DOCTOR);

        when(userRepository.existsByEmail("vikram@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .satisfies(ex -> {
                    BadRequestException badRequest = (BadRequestException) ex;
                    assertThat(badRequest.getFieldErrors()).containsKeys(
                            "specialization", "qualification", "experience", "consultationFee");
                });
    }
}
