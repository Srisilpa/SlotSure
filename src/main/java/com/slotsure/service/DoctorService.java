package com.slotsure.service;

import com.slotsure.dto.DoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Provides public read-only doctor listing operations.
 */
@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    /**
     * Returns all approved, active doctors whose associated user accounts are enabled.
     */
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAllApprovedDoctors() {
        return doctorRepository.findAllApprovedAndActiveDoctors(DoctorStatus.APPROVED)
                .stream()
                .filter(this::isPubliclyVisible)
                .map(this::toDoctorResponse)
                .toList();
    }

    /**
     * Searches approved, active, and enabled doctors by specialization (case-insensitive).
     * Returns an empty list for null or blank inputs instead of returning all doctors.
     */
    @Transactional(readOnly = true)
    public List<DoctorResponse> searchDoctorsBySpecialization(String specialization) {
        if (!StringUtils.hasText(specialization)) {
            return List.of();
        }
        return doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                        DoctorStatus.APPROVED,
                        specialization.trim())
                .stream()
                .filter(this::isPubliclyVisible)
                .map(this::toDoctorResponse)
                .toList();
    }

    /**
     * Returns an approved, active, and enabled doctor's public profile by ID.
     */
    @Transactional(readOnly = true)
    public DoctorResponse getApprovedDoctorById(Long doctorId) {
        if (doctorId == null || doctorId <= 0) {
            throw new ResourceNotFoundException("Doctor not found with id: " + doctorId);
        }
        return doctorRepository.findApprovedAndActiveDoctorById(doctorId, DoctorStatus.APPROVED)
                .filter(this::isPubliclyVisible)
                .map(this::toDoctorResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
    }

    private boolean isPubliclyVisible(Doctor doctor) {
        return doctor.getStatus() == DoctorStatus.APPROVED
                && doctor.isActive()
                && doctor.getUser() != null
                && doctor.getUser().isEnabled();
    }

    private DoctorResponse toDoctorResponse(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(),
                doctor.getUser().getFullName(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getExperience(),
                doctor.getConsultationFee()
        );
    }
}
