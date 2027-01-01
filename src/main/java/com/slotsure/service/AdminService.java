package com.slotsure.service;

import com.slotsure.dto.DoctorApplicationResponse;
import com.slotsure.dto.DoctorStatusUpdateResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Handles admin operations for reviewing, approving, and rejecting doctor applications.
 */
@Service
public class AdminService {

    private final DoctorRepository doctorRepository;

    public AdminService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    /**
     * Returns all doctor applications currently in PENDING status.
     */
    @Transactional(readOnly = true)
    public List<DoctorApplicationResponse> getPendingDoctors() {
        return doctorRepository.findAllWithUserByStatus(DoctorStatus.PENDING)
                .stream()
                .map(this::toApplicationResponse)
                .toList();
    }
    /**
     * Returns all doctor applications regardless of their status.
     */
    @Transactional(readOnly = true)
    public List<DoctorApplicationResponse> getAllDoctors() {
        return doctorRepository.findAllWithUser()
                .stream()
                .map(this::toApplicationResponse)
                .toList();
    }
    /**
     * Searches all doctors by name, email, or specialization.
     */
    @Transactional(readOnly = true)
    public List<DoctorApplicationResponse> searchDoctors(String search) {

        if (!StringUtils.hasText(search)) {
            return getAllDoctors();
        }

        return doctorRepository.searchDoctors(search.trim())
                .stream()
                .map(this::toApplicationResponse)
                .toList();
    }
    /**
     * Returns detailed application information for a single doctor.
     */
    @Transactional(readOnly = true)
    public DoctorApplicationResponse getDoctorApplication(Long doctorId) {
        Doctor doctor = findDoctorWithUserOrThrow(doctorId);
        return toApplicationResponse(doctor);
    }

    /**
     * Approves a PENDING doctor application, setting status=APPROVED and active=true.
     */
    @Transactional
    public DoctorStatusUpdateResponse approveDoctor(Long doctorId) {
        return transitionPendingDoctor(
                doctorId,
                DoctorStatus.APPROVED,
                true,
                "Doctor application approved successfully"
        );
    }

    /**
     * Rejects a PENDING doctor application, setting status=REJECTED and active=false.
     */
    @Transactional
    public DoctorStatusUpdateResponse rejectDoctor(Long doctorId) {
        return transitionPendingDoctor(
                doctorId,
                DoctorStatus.REJECTED,
                false,
                "Doctor application rejected"
        );
    }

    private DoctorStatusUpdateResponse transitionPendingDoctor(Long doctorId,
                                                             DoctorStatus targetStatus,
                                                             boolean active,
                                                             String message) {
    	Doctor doctor = findDoctorWithUserOrThrow(doctorId);

    	if (doctor.getUser().getDeletedAt() != null) {
    	    throw new BadRequestException(
    	            "Deleted doctor accounts cannot be approved or rejected"
    	    );
    	}

    	if (doctor.getStatus() != DoctorStatus.PENDING) {
            throw new BadRequestException(
                    "Only PENDING doctor applications can be updated. Current status: " + doctor.getStatus()
            );
        }

        doctor.setStatus(targetStatus);
        doctor.setActive(active);
        Doctor savedDoctor = doctorRepository.save(doctor);
        User user = savedDoctor.getUser();

        return new DoctorStatusUpdateResponse(
                savedDoctor.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                savedDoctor.getStatus(),
                savedDoctor.isActive(),
                message
        );
    }

    private Doctor findDoctorWithUserOrThrow(Long doctorId) {
        return doctorRepository.findByIdWithUser(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));
    }

    private DoctorApplicationResponse toApplicationResponse(Doctor doctor) {
        User user = doctor.getUser();
        return new DoctorApplicationResponse(
                doctor.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getExperience(),
                doctor.getConsultationFee(),
                doctor.getStatus(),
                doctor.isActive(),
                user.getCreatedAt()
        );
    }
}
