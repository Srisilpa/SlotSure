package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.dto.LoginRequest;
import com.slotsure.dto.LoginResponse;
import com.slotsure.dto.RegisterRequest;
import com.slotsure.dto.RegisterResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Patient;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.AccountStatusException;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.DuplicateEmailException;
import com.slotsure.exception.InvalidCredentialsException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;
import com.slotsure.security.JwtService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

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

    @Mock
    private EmailVerificationService emailVerificationService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();

        jwtService = new JwtService(
                "test-secret-key-for-slotsure-unit-tests-256-bits",
                3600000L
        );

        authService = new AuthService(
                userRepository,
                patientRepository,
                doctorRepository,
                passwordEncoder,
                jwtService,
                emailVerificationService
        );
    }

    @Test
    void registerPatient_savesUserWithEncodedPasswordAndPatientProfile() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Anita Sharma");
        request.setEmail("Anita@Example.com");
        request.setPassword("secret123");
        request.setRole(Role.PATIENT);
        request.setPhoneNumber("9876543210");

        when(userRepository.existsByEmail("anita@example.com"))
                .thenReturn(false);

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
        assertThat(savedUser.isEmailVerified()).isFalse();

        verify(patientRepository).save(any(Patient.class));
        verify(doctorRepository, never()).save(any(Doctor.class));
        verify(emailVerificationService).sendVerificationOtp(savedUser);

        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getProfileId()).isEqualTo(10L);
        assertThat(response.getRole()).isEqualTo(Role.PATIENT);
        assertThat(response.getMessage()).contains("verification OTP");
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

        when(userRepository.existsByEmail("vikram@example.com"))
                .thenReturn(false);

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

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        assertThat(userCaptor.getValue().isEmailVerified()).isFalse();

        verify(emailVerificationService).sendVerificationOtp(userCaptor.getValue());

        assertThat(response.getUserId()).isEqualTo(2L);
        assertThat(response.getProfileId()).isEqualTo(20L);
        assertThat(response.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(response.getMessage()).contains("verify your email");
        assertThat(response.getMessage()).contains("pending admin approval");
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
        verify(emailVerificationService, never()).sendVerificationOtp(any(User.class));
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
        verify(emailVerificationService, never()).sendVerificationOtp(any(User.class));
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

        verify(emailVerificationService, never()).sendVerificationOtp(any(User.class));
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
                            "specialization",
                            "qualification",
                            "experience",
                            "consultationFee"
                    );
                });

        verify(emailVerificationService, never()).sendVerificationOtp(any(User.class));
    }

    @Test
    void registerDeletedPatient_restoresExistingAccountAndProfile() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Anita Sharma");
        request.setEmail("anita@example.com");
        request.setPassword("newPassword123");
        request.setRole(Role.PATIENT);
        request.setPhoneNumber("9876543210");

        User deletedUser = createUser(
                1L,
                "Anita Sharma",
                "deleted-test@slotsure.invalid",
                "oldPassword",
                Role.PATIENT,
                false
        );

        deletedUser.setDeletedEmail("anita@example.com");
        deletedUser.setDeletedAt(LocalDateTime.now());
        deletedUser.setEmailVerified(false);

        Patient existingPatient = new Patient();
        existingPatient.setId(10L);
        existingPatient.setUser(deletedUser);

        when(userRepository.existsByEmail("anita@example.com"))
                .thenReturn(false);

        when(userRepository.findByDeletedEmail("anita@example.com"))
                .thenReturn(Optional.of(deletedUser));

        when(patientRepository.findByUserId(1L))
                .thenReturn(Optional.of(existingPatient));

        RegisterResponse response = authService.register(request);

        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getProfileId()).isEqualTo(10L);

        assertThat(deletedUser.getEmail()).isEqualTo("anita@example.com");
        assertThat(deletedUser.getDeletedEmail()).isNull();
        assertThat(deletedUser.getDeletedAt()).isNull();
        assertThat(deletedUser.isEnabled()).isTrue();
        assertThat(deletedUser.isEmailVerified()).isFalse();
        assertThat(deletedUser.isPhoneVerified()).isFalse();

        assertThat(passwordEncoder.matches(
                "newPassword123",
                deletedUser.getPassword()
        )).isTrue();

        assertThat(existingPatient.getPhoneNumber())
                .isEqualTo("+919876543210");

        verify(userRepository).save(deletedUser);
        verify(patientRepository).save(existingPatient);
        verify(emailVerificationService).sendVerificationOtp(deletedUser);
    }

    @Test
    void registerDeletedDoctor_restoresExistingAccountAndRequiresApproval() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Dr. Vikram Rao");
        request.setEmail("vikram@example.com");
        request.setPassword("newDoctorPass123");
        request.setRole(Role.DOCTOR);
        request.setSpecialization("Neurology");
        request.setQualification("MBBS, MD");
        request.setExperience(10);
        request.setConsultationFee(new BigDecimal("900.00"));

        User deletedUser = createUser(
                2L,
                "Dr. Vikram Rao",
                "deleted-doctor@slotsure.invalid",
                "oldPassword",
                Role.DOCTOR,
                false
        );

        deletedUser.setDeletedEmail("vikram@example.com");
        deletedUser.setDeletedAt(LocalDateTime.now());

        Doctor existingDoctor = new Doctor();
        existingDoctor.setId(20L);
        existingDoctor.setUser(deletedUser);
        existingDoctor.setStatus(DoctorStatus.APPROVED);
        existingDoctor.setActive(true);

        when(userRepository.existsByEmail("vikram@example.com"))
                .thenReturn(false);

        when(userRepository.findByDeletedEmail("vikram@example.com"))
                .thenReturn(Optional.of(deletedUser));

        when(doctorRepository.findByUserId(2L))
                .thenReturn(Optional.of(existingDoctor));

        RegisterResponse response = authService.register(request);

        assertThat(response.getUserId()).isEqualTo(2L);
        assertThat(response.getProfileId()).isEqualTo(20L);

        assertThat(deletedUser.getEmail()).isEqualTo("vikram@example.com");
        assertThat(deletedUser.getDeletedEmail()).isNull();
        assertThat(deletedUser.getDeletedAt()).isNull();
        assertThat(deletedUser.isEnabled()).isTrue();
        assertThat(deletedUser.isEmailVerified()).isFalse();

        assertThat(existingDoctor.getSpecialization()).isEqualTo("Neurology");
        assertThat(existingDoctor.getQualification()).isEqualTo("MBBS, MD");
        assertThat(existingDoctor.getExperience()).isEqualTo(10);
        assertThat(existingDoctor.getConsultationFee())
                .isEqualByComparingTo("900.00");
        assertThat(existingDoctor.getStatus()).isEqualTo(DoctorStatus.PENDING);
        assertThat(existingDoctor.isActive()).isFalse();

        verify(userRepository).save(deletedUser);
        verify(doctorRepository).save(existingDoctor);
        verify(emailVerificationService).sendVerificationOtp(deletedUser);
    }

    @Test
    void loginPatient_returnsJwtTokenAndUserDetails() {

        User user = createUser(
                1L,
                "Anita Sharma",
                "anita@example.com",
                "secret123",
                Role.PATIENT,
                true
        );

        when(userRepository.findByEmail("anita@example.com"))
                .thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest();
        request.setEmail("Anita@Example.com");
        request.setPassword("secret123");

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("anita@example.com");
        assertThat(response.getRole()).isEqualTo(Role.PATIENT);
        assertThat(jwtService.isTokenValid(response.getToken())).isTrue();
        assertThat(jwtService.extractUserId(response.getToken())).isEqualTo(1L);
        assertThat(jwtService.extractEmail(response.getToken())).isEqualTo("anita@example.com");
        assertThat(jwtService.extractRole(response.getToken())).isEqualTo("PATIENT");
    }

    @Test
    void loginUnverifiedUser_throwsAccountStatusException() {

        User user = createUser(
                6L,
                "Unverified Patient",
                "unverified@example.com",
                "secret123",
                Role.PATIENT,
                true
        );

        user.setEmailVerified(false);

        when(userRepository.findByEmail("unverified@example.com"))
                .thenReturn(Optional.of(user));

        LoginRequest request = new LoginRequest();
        request.setEmail("unverified@example.com");
        request.setPassword("secret123");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AccountStatusException.class)
                .hasMessage("Please verify your email before logging in");
    }

    @Test
    void loginApprovedDoctor_returnsJwtToken() {

        User user = createUser(
                2L,
                "Dr. Vikram Rao",
                "vikram@example.com",
                "doctorPass1",
                Role.DOCTOR,
                true
        );

        Doctor doctor = new Doctor();
        doctor.setId(20L);
        doctor.setUser(user);
        doctor.setStatus(DoctorStatus.APPROVED);
        doctor.setActive(true);

        when(userRepository.findByEmail("vikram@example.com"))
                .thenReturn(Optional.of(user));

        when(doctorRepository.findByUserId(2L))
                .thenReturn(Optional.of(doctor));

        LoginRequest request = new LoginRequest();
        request.setEmail("vikram@example.com");
        request.setPassword("doctorPass1");

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getRole()).isEqualTo(Role.DOCTOR);
        assertThat(jwtService.extractRole(response.getToken())).isEqualTo("DOCTOR");
    }

    @Test
    void loginPendingDoctor_throwsAccountStatusException() {

        User user = createUser(
                3L,
                "Dr. Pending",
                "pending@example.com",
                "doctorPass1",
                Role.DOCTOR,
                true
        );

        Doctor doctor = new Doctor();
        doctor.setId(30L);
        doctor.setUser(user);
        doctor.setStatus(DoctorStatus.PENDING);

        when(userRepository.findByEmail("pending@example.com"))
                .thenReturn(Optional.of(user));

        when(doctorRepository.findByUserId(3L))
                .thenReturn(Optional.of(doctor));

        LoginRequest request = new LoginRequest();
        request.setEmail("pending@example.com");
        request.setPassword("doctorPass1");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AccountStatusException.class)
                .hasMessageContaining("pending");
    }

    @Test
    void loginRejectedDoctor_throwsAccountStatusException() {

        User user = createUser(
                4L,
                "Dr. Rejected",
                "rejected@example.com",
                "doctorPass1",
                Role.DOCTOR,
                true
        );

        Doctor doctor = new Doctor();
        doctor.setId(40L);
        doctor.setUser(user);
        doctor.setStatus(DoctorStatus.REJECTED);

        when(userRepository.findByEmail("rejected@example.com"))
                .thenReturn(Optional.of(user));

        when(doctorRepository.findByUserId(4L))
                .thenReturn(Optional.of(doctor));

        LoginRequest request = new LoginRequest();
        request.setEmail("rejected@example.com");
        request.setPassword("doctorPass1");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AccountStatusException.class)
                .hasMessageContaining("rejected");
    }

    @Test
    void login_throwsInvalidCredentialsException_whenEmailNotFoundOrPasswordMismatch() {

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        LoginRequest missingEmailRequest = new LoginRequest();
        missingEmailRequest.setEmail("missing@example.com");
        missingEmailRequest.setPassword("secret123");

        assertThatThrownBy(() -> authService.login(missingEmailRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");

        User user = createUser(
                5L,
                "Anita Sharma",
                "anita@example.com",
                "correctPass",
                Role.PATIENT,
                true
        );

        when(userRepository.findByEmail("anita@example.com"))
                .thenReturn(Optional.of(user));

        LoginRequest wrongPassRequest = new LoginRequest();
        wrongPassRequest.setEmail("anita@example.com");
        wrongPassRequest.setPassword("wrongPass");

        assertThatThrownBy(() -> authService.login(wrongPassRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    private User createUser(
            Long id,
            String fullName,
            String email,
            String rawPassword,
            Role role,
            boolean enabled) {

        User user = new User();
        user.setId(id);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEnabled(enabled);
        user.setEmailVerified(true);

        return user;
    }
}
