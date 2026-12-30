
package com.slotsure.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;

@Service
public class AdminDoctorService {

    private final DoctorRepository doctorRepository;

    public AdminDoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    /**
     * Retrieves all doctors or searches by name, email, or specialization.
     */
    @Transactional(readOnly = true)
    public List<AdminDoctorResponse> getAllDoctors(String search, DoctorStatus status) {

        List<Doctor> doctors;

        if (search != null && !search.isBlank()) {
            doctors = doctorRepository.searchDoctors(search.trim());

            if (status != null) {
                doctors = doctors.stream()
                        .filter(doctor -> doctor.getStatus() == status)
                        .toList();
            }

        } else if (status != null) {
            doctors = doctorRepository.findAllWithUserByStatus(status);

        } else {
            doctors = doctorRepository.findAllWithUser();
        }

        return doctors.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Retrieves an individual doctor by ID.
     */
    @Transactional(readOnly = true)
    public AdminDoctorResponse getDoctorById(Long doctorId) {

        if (doctorId == null || doctorId <= 0) {
            throw new BadRequestException("Valid doctor ID is required");
        }

        Doctor doctor = doctorRepository.findByIdWithUser(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found"));

        return mapToResponse(doctor);
    }

    /**
     * Converts a Doctor entity into an admin response.
     */
    private AdminDoctorResponse mapToResponse(Doctor doctor) {

        return new AdminDoctorResponse(
                doctor.getId(),
                doctor.getUser().getId(),
                doctor.getUser().getFullName(),
                doctor.getUser().getEmail(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getExperience(),
                doctor.getConsultationFee(),
                doctor.getStatus(),
                doctor.isActive(),
                doctor.getUser().isEnabled(),
                doctor.getUser().isEmailVerified(),
                doctor.getUser().getCreatedAt()
        );
    }
}
