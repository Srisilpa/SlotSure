package com.slotsure.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.UserRepository;

@Service
public class AdminDoctorService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminDoctorService(
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AdminDoctorResponse> getAllDoctors(
            String search, DoctorStatus status) {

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

    @Transactional(readOnly = true)
    public AdminDoctorResponse getDoctorById(Long doctorId) {

        if (doctorId == null || doctorId <= 0) {
            throw new BadRequestException("Valid doctor ID is required");
        }

        Doctor doctor = findDoctorOrThrow(doctorId);

        return mapToResponse(doctor);
    }

    /**
     * Soft-deletes a doctor account while preserving profile and appointments.
     */
    @Transactional
    public void deleteDoctor(Long doctorId) {

        Doctor doctor = findDoctorOrThrow(doctorId);
        User user = doctor.getUser();

        if (user.getDeletedAt() != null) {
            throw new BadRequestException(
                    "Doctor account has already been deleted");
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

        doctor.setActive(false);

        userRepository.save(user);
        doctorRepository.save(doctor);
    }

    private Doctor findDoctorOrThrow(Long doctorId) {

        if (doctorId == null || doctorId <= 0) {
            throw new BadRequestException("Valid doctor ID is required");
        }

        return doctorRepository.findByIdWithUser(doctorId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Doctor not found"));
    }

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
