package com.slotsure.service;

import com.slotsure.dto.DoctorAvailabilityRequest;
import com.slotsure.dto.DoctorAvailabilityResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.exception.AccountStatusException;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ConflictException;
import com.slotsure.exception.ForbiddenException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages availability schedules for authenticated, approved, and active doctors.
 */
@Service
public class DoctorAvailabilityService {

    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;

    public DoctorAvailabilityService(DoctorRepository doctorRepository,
                                     DoctorAvailabilityRepository doctorAvailabilityRepository) {
        this.doctorRepository = doctorRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
    }

    /**
     * Adds a new availability window for the authenticated doctor.
     */
    @Transactional
    public DoctorAvailabilityResponse addAvailability(String doctorEmail, DoctorAvailabilityRequest request) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        validateAvailabilityRequest(request);
        ensureNoConflict(doctor.getId(), request.getAvailableDate(), request.getStartTime(), request.getEndTime(), null);

        DoctorAvailability availability = new DoctorAvailability();
        availability.setDoctor(doctor);
        availability.setAvailableDate(request.getAvailableDate());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setSlotDurationMinutes(request.getSlotDurationMinutes());

        DoctorAvailability saved = doctorAvailabilityRepository.save(availability);
        return toResponse(saved);
    }

    /**
     * Returns all availability windows for the authenticated doctor.
     */
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponse> getMyAvailabilities(String doctorEmail) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        return doctorAvailabilityRepository.findByDoctorIdOrderByAvailableDateAscStartTimeAsc(doctor.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns availability windows for the authenticated doctor on a specific date.
     */
    @Transactional(readOnly = true)
    public List<DoctorAvailabilityResponse> getMyAvailabilityByDate(String doctorEmail, LocalDate date) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        return doctorAvailabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(doctor.getId(), date)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns distinct dates for which the authenticated doctor has configured availability.
     */
    @Transactional(readOnly = true)
    public List<LocalDate> getMyAvailableDates(String doctorEmail) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        return doctorAvailabilityRepository.findDistinctAvailableDatesByDoctorId(doctor.getId());
    }

    /**
     * Updates an existing availability window owned by the authenticated doctor.
     */
    @Transactional
    public DoctorAvailabilityResponse updateAvailability(String doctorEmail,
                                                       Long availabilityId,
                                                       DoctorAvailabilityRequest request) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        DoctorAvailability existing = findOwnedAvailability(availabilityId, doctor.getId());

        validateAvailabilityRequest(request);
        ensureNoConflict(
                doctor.getId(),
                request.getAvailableDate(),
                request.getStartTime(),
                request.getEndTime(),
                availabilityId
        );

        existing.setAvailableDate(request.getAvailableDate());
        existing.setStartTime(request.getStartTime());
        existing.setEndTime(request.getEndTime());
        existing.setSlotDurationMinutes(request.getSlotDurationMinutes());

        DoctorAvailability updated = doctorAvailabilityRepository.save(existing);
        return toResponse(updated);
    }

    /**
     * Deletes an availability window owned by the authenticated doctor.
     */
    @Transactional
    public void deleteAvailability(String doctorEmail, Long availabilityId) {
        Doctor doctor = resolveApprovedActiveDoctor(doctorEmail);
        DoctorAvailability existing = findOwnedAvailability(availabilityId, doctor.getId());
        doctorAvailabilityRepository.delete(existing);
    }

    private Doctor resolveApprovedActiveDoctor(String doctorEmail) {
        if (doctorEmail == null || doctorEmail.isBlank()) {
            throw new AccountStatusException("Authenticated doctor identity is required");
        }

        Doctor doctor = doctorRepository.findWithUserByUserEmail(doctorEmail.trim().toLowerCase())
                .orElseThrow(() -> new AccountStatusException("Doctor profile not found"));

        if (doctor.getStatus() != DoctorStatus.APPROVED) {
            throw new AccountStatusException("Only approved doctors can manage availability");
        }
        if (!doctor.isActive() || !doctor.getUser().isEnabled()) {
            throw new AccountStatusException("Doctor account is not active");
        }
        return doctor;
    }

    private DoctorAvailability findOwnedAvailability(Long availabilityId, Long doctorId) {
        DoctorAvailability availability = doctorAvailabilityRepository.findByIdWithDoctor(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Availability not found with id: " + availabilityId));

        if (!availability.getDoctor().getId().equals(doctorId)) {
            throw new ForbiddenException("You are not allowed to access or modify another doctor's availability");
        }
        return availability;
    }

    private void validateAvailabilityRequest(DoctorAvailabilityRequest request) {
        if (request == null) {
            throw new BadRequestException("Availability request is required");
        }
        if (request.getAvailableDate() == null) {
            throw new BadRequestException("Available date is required");
        }
        if (request.getAvailableDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Available date cannot be in the past");
        }
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new BadRequestException("Start time and end time are required");
        }
        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw new BadRequestException("Start time must be before end time");
        }
        if (request.getSlotDurationMinutes() == null || request.getSlotDurationMinutes() <= 0) {
            throw new BadRequestException("Slot duration must be greater than 0 minutes");
        }

        long totalMinutes = Duration.between(request.getStartTime(), request.getEndTime()).toMinutes();
        if (request.getSlotDurationMinutes() > totalMinutes) {
            throw new BadRequestException("Time range must be at least as long as the slot duration");
        }
    }

    private void ensureNoConflict(Long doctorId,
                                  LocalDate date,
                                  LocalTime startTime,
                                  LocalTime endTime,
                                  Long excludeAvailabilityId) {
        List<DoctorAvailability> existingForDate =
                doctorAvailabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(doctorId, date);

        for (DoctorAvailability existing : existingForDate) {
            if (excludeAvailabilityId != null && existing.getId().equals(excludeAvailabilityId)) {
                continue;
            }
            if (existing.getStartTime().equals(startTime) && existing.getEndTime().equals(endTime)) {
                throw new ConflictException("Duplicate availability already exists for " + date
                        + " (" + startTime + " - " + endTime + ")");
            }
            if (startTime.isBefore(existing.getEndTime()) && existing.getStartTime().isBefore(endTime)) {
                throw new ConflictException("Availability overlaps with existing window "
                        + existing.getStartTime() + " - " + existing.getEndTime() + " on " + date);
            }
        }
    }

    private DoctorAvailabilityResponse toResponse(DoctorAvailability availability) {
        return new DoctorAvailabilityResponse(
                availability.getId(),
                availability.getDoctor().getId(),
                availability.getAvailableDate(),
                availability.getStartTime(),
                availability.getEndTime(),
                availability.getSlotDurationMinutes(),
                availability.getCreatedAt()
        );
    }
}
