package com.slotsure.service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.PatientProfileResponse;
import com.slotsure.dto.PatientProfileUpdateRequest;
import com.slotsure.entity.Patient;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;

@Service
public class PatientProfileService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PatientProfileService(
            PatientRepository patientRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PatientProfileResponse getMyProfile() {

        Patient patient = getAuthenticatedPatient();

        return mapToResponse(patient);
    }

    @Transactional
    public PatientProfileResponse updateMyProfile(
            PatientProfileUpdateRequest request) {

        Patient patient = getAuthenticatedPatient();

        patient.getUser().setFullName(request.getFullName().trim());
        patient.setPhoneNumber(request.getPhoneNumber().trim());

        Patient savedPatient = patientRepository.save(patient);

        return mapToResponse(savedPatient);
    }

    /**
     * Soft-deletes the authenticated patient's account.
     */
    @Transactional
    public void deleteMyAccount(String password) {

        Patient patient = getAuthenticatedPatient();
        User user = patient.getUser();

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BadRequestException(
                    "Incorrect password. Account deletion was not completed."
            );
        }

        // Generate a unique replacement email to free the original address.
        String deletedEmail;

        do {
            deletedEmail = "deleted-" + UUID.randomUUID()
                    + "@slotsure.invalid";
        } while (userRepository.existsByEmail(deletedEmail));

        user.setDeletedEmail(user.getEmail());
        user.setEmail(deletedEmail);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setEnabled(false);
        user.setEmailVerified(false);
        user.setPhoneNumber(null);
        user.setPhoneVerified(false);
        user.setDeletedAt(LocalDateTime.now());

        // Clear the patient profile's copy of the phone number.
        patient.setPhoneNumber(null);

        userRepository.save(user);
        patientRepository.save(patient);

        // Appointment records and patient ID are deliberately preserved.
    }

    private Patient getAuthenticatedPatient() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                        .noneMatch(authority ->
                                authority.getAuthority().equals("ROLE_PATIENT"))) {

            throw new AccessDeniedException(
                    "Only authenticated patients can access their profile");
        }

        return patientRepository.findByUserEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient profile not found"));
    }

    private PatientProfileResponse mapToResponse(Patient patient) {

        return new PatientProfileResponse(
                patient.getId(),
                patient.getUser().getFullName(),
                patient.getUser().getEmail(),
                patient.getPhoneNumber()
        );
    }
}
