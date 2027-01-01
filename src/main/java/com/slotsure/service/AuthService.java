package com.slotsure.service;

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

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Handles user registration and authentication.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailVerificationService emailVerificationService;

    public AuthService(
            UserRepository userRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailVerificationService emailVerificationService) {

        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailVerificationService = emailVerificationService;
    }

    /**
     * Registers a new account or restores a previously deleted account.
     */
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (request.getRole() == Role.ADMIN) {
            throw new BadRequestException(
                    "Public registration is not allowed for ADMIN role"
            );
        }

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(
                    "Email is already registered: " + normalizedEmail
            );
        }

        validateRoleSpecificFields(request);

        String normalizedPhone = null;

        if (request.getRole() == Role.PATIENT) {
            normalizedPhone = normalizePhoneNumber(
                    request.getPhoneNumber()
            );
        }

        // Check whether this email belongs to a deleted account.
        User deletedUser = userRepository
                .findByDeletedEmail(normalizedEmail)
                .orElse(null);

        if (deletedUser != null) {
            if (deletedUser.getDeletedAt() == null) {
                throw new BadRequestException(
                        "This email cannot be used for registration."
                );
            }

            if (deletedUser.getRole() != request.getRole()) {
                throw new BadRequestException(
                        "Please register using your original account type."
                );
            }

            return restoreDeletedAccount(
                    deletedUser,
                    request,
                    normalizedEmail,
                    normalizedPhone
            );
        }

        // Normal registration for a new user.
        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setEnabled(true);
        user.setEmailVerified(false);

        if (request.getRole() == Role.PATIENT) {
            user.setPhoneNumber(normalizedPhone);
            user.setPhoneVerified(false);
        }

        User savedUser = userRepository.save(user);

        if (request.getRole() == Role.PATIENT) {

            Patient patient = new Patient();
            patient.setUser(savedUser);
            patient.setPhoneNumber(normalizedPhone);

            Patient savedPatient = patientRepository.save(patient);

            emailVerificationService.sendVerificationOtp(savedUser);

            return new RegisterResponse(
                    savedUser.getId(),
                    savedPatient.getId(),
                    savedUser.getFullName(),
                    savedUser.getEmail(),
                    savedUser.getRole(),
                    "Patient registered successfully. Please check your email for the verification OTP."
            );
        }

        Doctor doctor = new Doctor();

        doctor.setUser(savedUser);
        doctor.setSpecialization(request.getSpecialization().trim());
        doctor.setQualification(request.getQualification().trim());
        doctor.setExperience(request.getExperience());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setStatus(DoctorStatus.PENDING);
        doctor.setActive(false);

        Doctor savedDoctor = doctorRepository.save(doctor);

        emailVerificationService.sendVerificationOtp(savedUser);

        return new RegisterResponse(
                savedUser.getId(),
                savedDoctor.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole(),
                "Doctor registered successfully. Please verify your email. Your account is also pending admin approval."
        );
    }

    /**
     * Restores an existing deleted patient or doctor account.
     */
    private RegisterResponse restoreDeletedAccount(
            User user,
            RegisterRequest request,
            String normalizedEmail,
            String normalizedPhone) {

        // Restore the existing User record.
        // Preserve the original full name and user ID.
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(true);
        user.setEmailVerified(false);
        user.setPhoneVerified(false);
        user.setDeletedAt(null);
        user.setDeletedEmail(null);

        if (request.getRole() == Role.PATIENT) {

            user.setPhoneNumber(normalizedPhone);

            Patient patient = patientRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Patient profile not found for deleted account"
                    ));

            patient.setPhoneNumber(normalizedPhone);

            userRepository.save(user);
            patientRepository.save(patient);

            emailVerificationService.sendVerificationOtp(user);

            return new RegisterResponse(
                    user.getId(),
                    patient.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole(),
                    "Your previous patient account has been restored. Please check your email for the verification OTP and verify your mobile number."
            );
        }

        // Restore the existing Doctor record.
        user.setPhoneNumber(null);

        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Doctor profile not found for deleted account"
                ));

        doctor.setSpecialization(request.getSpecialization().trim());
        doctor.setQualification(request.getQualification().trim());
        doctor.setExperience(request.getExperience());
        doctor.setConsultationFee(request.getConsultationFee());

        // Require fresh admin approval.
        doctor.setStatus(DoctorStatus.PENDING);
        doctor.setActive(false);

        userRepository.save(user);
        doctorRepository.save(doctor);

        emailVerificationService.sendVerificationOtp(user);

        return new RegisterResponse(
                user.getId(),
                doctor.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "Your previous doctor account has been restored. Please verify your email. Your account is pending fresh admin approval."
        );
    }

    /**
     * Authenticates a user using email and password.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Invalid email or password"
                ));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        if (!user.isEnabled() || user.getDeletedAt() != null) {
            throw new AccountStatusException(
                    "This account is disabled or has been deleted"
            );
        }

        if (!user.isEmailVerified()) {
            throw new AccountStatusException(
                    "Please verify your email before logging in"
            );
        }

        if (user.getRole() == Role.DOCTOR) {

            Doctor doctor = doctorRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new AccountStatusException(
                            "Doctor profile not found"
                    ));

            if (doctor.getStatus() == DoctorStatus.PENDING) {
                throw new AccountStatusException(
                        "Doctor account is pending admin approval"
                );
            }

            if (doctor.getStatus() == DoctorStatus.REJECTED) {
                throw new AccountStatusException(
                        "Doctor account has been rejected"
                );
            }

            if (doctor.getStatus() != DoctorStatus.APPROVED) {
                throw new AccountStatusException(
                        "Doctor account is not approved for login"
                );
            }
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                jwtService.getExpirationMs(),
                "Login successful"
        );
    }

    /**
     * Validates role-specific registration fields.
     */
    private void validateRoleSpecificFields(RegisterRequest request) {

        Map<String, String> errors = new LinkedHashMap<>();

        if (request.getRole() == Role.PATIENT) {

            if (!StringUtils.hasText(request.getPhoneNumber())) {
                errors.put(
                        "phoneNumber",
                        "Phone number is required for patient registration"
                );
            }

        } else if (request.getRole() == Role.DOCTOR) {

            if (!StringUtils.hasText(request.getSpecialization())) {
                errors.put(
                        "specialization",
                        "Specialization is required for doctor registration"
                );
            }

            if (!StringUtils.hasText(request.getQualification())) {
                errors.put(
                        "qualification",
                        "Qualification is required for doctor registration"
                );
            }

            if (request.getExperience() == null) {
                errors.put(
                        "experience",
                        "Experience is required for doctor registration"
                );
            }

            if (request.getConsultationFee() == null) {
                errors.put(
                        "consultationFee",
                        "Consultation fee is required for doctor registration"
                );
            }
        }

        if (!errors.isEmpty()) {
            throw new BadRequestException(
                    "Validation failed",
                    errors
            );
        }
    }

    /**
     * Converts Indian 10-digit numbers into E.164 format
     * and validates international phone numbers.
     */
    private String normalizePhoneNumber(String phoneNumber) {

        String phone = phoneNumber.trim();

        if (phone.matches("^[6-9][0-9]{9}$")) {
            return "+91" + phone;
        }

        if (phone.matches("^\\+[1-9][0-9]{7,14}$")) {
            return phone;
        }

        throw new BadRequestException(
                "Please provide a valid phone number with country code"
        );
    }
}
