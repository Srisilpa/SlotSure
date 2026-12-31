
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
import com.slotsure.exception.ConflictException;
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
 * Handles user registration for PATIENT and DOCTOR accounts.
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
     * Registers a new PATIENT or DOCTOR account.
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

        // Normalize and validate patient phone number before saving.
        String normalizedPhone = null;

        if (request.getRole() == Role.PATIENT) {

            normalizedPhone = normalizePhoneNumber(
                    request.getPhoneNumber()
            );

            if (userRepository.existsByPhoneNumber(normalizedPhone)) {
                throw new ConflictException(
                        "Phone number is already registered"
                );
            }
        }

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

        // Patient registration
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

        // Doctor registration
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

        if (!user.isEnabled()) {
            throw new AccountStatusException("Account is disabled");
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

        // Indian 10-digit number
        if (phone.matches("^[6-9][0-9]{9}$")) {
            return "+91" + phone;
        }

        // International E.164 number
        if (phone.matches("^\\+[1-9][0-9]{7,14}$")) {
            return phone;
        }

        throw new BadRequestException(
                "Please provide a valid phone number with country code"
        );
    }
}
