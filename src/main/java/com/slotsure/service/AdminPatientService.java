
package com.slotsure.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminPatientResponse;
import com.slotsure.entity.Patient;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;

@Service
public class AdminPatientService {

    private final PatientRepository patientRepository;

    public AdminPatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    /**
     * Retrieves all patients or searches by name/email.
     */
    @Transactional(readOnly = true)
    public List<AdminPatientResponse> getAllPatients(String search) {

        List<Patient> patients;

        if (search == null || search.isBlank()) {
            patients = patientRepository.findAllWithUser();
        } else {
            patients = patientRepository.searchPatients(search.trim());
        }

        return patients.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Retrieves an individual patient by ID.
     */
    @Transactional(readOnly = true)
    public AdminPatientResponse getPatientById(Long patientId) {

        if (patientId == null || patientId <= 0) {
            throw new BadRequestException("Valid patient ID is required");
        }

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        return mapToResponse(patient);
    }

    /**
     * Converts a Patient entity into an admin response.
     */
    private AdminPatientResponse mapToResponse(Patient patient) {

        return new AdminPatientResponse(
                patient.getId(),
                patient.getUser().getId(),
                patient.getUser().getFullName(),
                patient.getUser().getEmail(),
                patient.getPhoneNumber(),
                patient.getUser().isEnabled(),
                patient.getUser().isEmailVerified(),
                patient.getUser().getCreatedAt()
        );
    }
    /**
     * Disables a patient account.
     */
    @Transactional
    public AdminPatientResponse disablePatient(Long patientId) {

        if (patientId == null || patientId <= 0) {
            throw new BadRequestException("Valid patient ID is required");
        }

        Patient patient = patientRepository.findByIdWithUser(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        patient.getUser().setEnabled(false);

        return mapToResponse(patient);
    }
    /**
     * Enables a patient account.
     */
    @Transactional
    public AdminPatientResponse enablePatient(Long patientId) {

        if (patientId == null || patientId <= 0) {
            throw new BadRequestException("Valid patient ID is required");
        }

        Patient patient = patientRepository.findByIdWithUser(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        patient.getUser().setEnabled(true);

        return mapToResponse(patient);
    }
}
