package com.slotsure.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.DoctorProfileResponse;
import com.slotsure.dto.DoctorProfileUpdateRequest;
import com.slotsure.entity.Doctor;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;

@Service
public class DoctorProfileService {

    private final DoctorRepository doctorRepository;

    public DoctorProfileService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public DoctorProfileResponse getMyProfile() {
        Doctor doctor = getAuthenticatedDoctor();
        return mapToResponse(doctor);
    }

    @Transactional
    public DoctorProfileResponse updateMyProfile(DoctorProfileUpdateRequest request) {

        Doctor doctor = getAuthenticatedDoctor();

        doctor.getUser().setFullName(request.getFullName().trim());
        doctor.setSpecialization(request.getSpecialization().trim());
        doctor.setQualification(request.getQualification().trim());
        doctor.setExperience(request.getExperience());
        doctor.setConsultationFee(request.getConsultationFee());

        Doctor savedDoctor = doctorRepository.save(doctor);

        return mapToResponse(savedDoctor);
    }

    private Doctor getAuthenticatedDoctor() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                        .noneMatch(authority ->
                                authority.getAuthority().equals("ROLE_DOCTOR"))) {

            throw new AccessDeniedException(
                    "Only authenticated doctors can access their profile");
        }

        return doctorRepository.findWithUserByUserEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor profile not found"));
    }

    private DoctorProfileResponse mapToResponse(Doctor doctor) {

        return new DoctorProfileResponse(
                doctor.getId(),
                doctor.getUser().getFullName(),
                doctor.getUser().getEmail(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getExperience(),
                doctor.getConsultationFee(),
                doctor.getStatus(),
                doctor.isActive()
        );
    }
}