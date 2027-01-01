package com.slotsure.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminPatientResponse;
import com.slotsure.entity.Patient;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.PatientRepository;
import com.slotsure.repository.UserRepository;

@Service
public class AdminPatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminPatientService(
            PatientRepository patientRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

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

    @Transactional(readOnly = true)
    public AdminPatientResponse getPatientById(Long patientId) {

        validatePatientId(patientId);

        Patient patient = patientRepository.findByIdWithUser(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        return mapToResponse(patient);
    }

    @Transactional
    public AdminPatientResponse disablePatient(Long patientId) {

        Patient patient = findPatientOrThrow(patientId);

        if (patient.getUser().getDeletedAt() != null) {
            throw new BadRequestException(
                    "Deleted patient accounts cannot be modified");
        }

        patient.getUser().setEnabled(false);

        return mapToResponse(patient);
    }

    @Transactional
    public AdminPatientResponse enablePatient(Long patientId) {

        Patient patient = findPatientOrThrow(patientId);

        if (patient.getUser().getDeletedAt() != null) {
            throw new BadRequestException(
                    "Deleted patient accounts cannot be re-enabled");
        }

        patient.getUser().setEnabled(true);

        return mapToResponse(patient);
    }

    /**
     * Soft-deletes a patient account while preserving profile and appointments.
     */
    @Transactional
    public void deletePatient(Long patientId) {

        Patient patient = findPatientOrThrow(patientId);
        User user = patient.getUser();

        if (user.getDeletedAt() != null) {
            throw new BadRequestException(
                    "Patient account has already been deleted");
        }

        String deletedEmail;

        do {
            deletedEmail = "deleted-" + UUID.randomUUID()
                    + "@slotsure.invalid";
        } while (userRepository.existsByEmail(deletedEmail));

        user.setDeletedEmail(user.getEmail());
        user.setEmail(deletedEmail);
        user.setPassword(
                passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setEnabled(false);
        user.setEmailVerified(false);
        user.setPhoneNumber(null);
        user.setPhoneVerified(false);
        user.setDeletedAt(LocalDateTime.now());

        patient.setPhoneNumber(null);

        userRepository.save(user);
        patientRepository.save(patient);
    }

    private Patient findPatientOrThrow(Long patientId) {

        validatePatientId(patientId);

        return patientRepository.findByIdWithUser(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));
    }

    private void validatePatientId(Long patientId) {

        if (patientId == null || patientId <= 0) {
            throw new BadRequestException(
                    "Valid patient ID is required");
        }
    }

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
}
