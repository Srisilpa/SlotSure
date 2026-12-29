package com.slotsure.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.PatientProfileResponse;
import com.slotsure.dto.PatientProfileUpdateRequest;
import com.slotsure.entity.Patient;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;

@Service
public class PatientProfileService {

    private final PatientRepository patientRepository;

    public PatientProfileService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    /**
     * Retrieves the authenticated patient's profile.
     */
    @Transactional(readOnly = true)
    public PatientProfileResponse getMyProfile() {

        Patient patient = getAuthenticatedPatient();

        return mapToResponse(patient);
    }

    /**
     * Updates the authenticated patient's profile.
     */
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
     * Retrieves the patient profile of the authenticated user.
     */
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

    /**
     * Converts a Patient entity into a response DTO.
     */
    private PatientProfileResponse mapToResponse(Patient patient) {

        return new PatientProfileResponse(
                patient.getId(),
                patient.getUser().getFullName(),
                patient.getUser().getEmail(),
                patient.getPhoneNumber()
        );
    }
}