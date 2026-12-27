
package com.slotsure.service;

import com.slotsure.dto.AvailableTimeSlotResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicDoctorAvailabilityService {

    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;

    public PublicDoctorAvailabilityService(
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository) {
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
    }

    /**
     * Returns future available dates for a publicly visible doctor.
     */
    @Transactional(readOnly = true)
    public List<LocalDate> getAvailableDates(Long doctorId) {

        validateDoctorId(doctorId);
        validatePublicDoctor(doctorId);

        return availabilityRepository.findFutureAvailableDatesByDoctorId(
                doctorId, LocalDate.now());
    }

    /**
     * Generates time slots from the doctor's configured availability.
     */
    @Transactional(readOnly = true)
    public List<AvailableTimeSlotResponse> getAvailableSlots(
            Long doctorId, LocalDate date) {

        validateDoctorId(doctorId);
        validatePublicDoctor(doctorId);

        if (date == null) {
            throw new BadRequestException("Date is required");
        }

        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException("Past dates are not allowed");
        }

        List<DoctorAvailability> availabilities =
                availabilityRepository
                    .findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                            doctorId, date);

        List<AvailableTimeSlotResponse> slots = new ArrayList<>();

        for (DoctorAvailability availability : availabilities) {

            LocalTime currentTime = availability.getStartTime();
            LocalTime endTime = availability.getEndTime();

            int duration = availability.getSlotDurationMinutes();

            while (true) {

                LocalTime slotEnd = currentTime.plusMinutes(duration);

                // Do not generate incomplete slots.
                if (slotEnd.isAfter(endTime)) {
                    break;
                }

                slots.add(new AvailableTimeSlotResponse(
                        currentTime, slotEnd));

                currentTime = slotEnd;
            }
        }

        return slots;
    }

    private void validateDoctorId(Long doctorId) {
        if (doctorId == null || doctorId <= 0) {
            throw new ResourceNotFoundException("Doctor not found");
        }
    }

    private void validatePublicDoctor(Long doctorId) {

        Doctor doctor = doctorRepository
                .findApprovedAndActiveDoctorById(
                        doctorId, DoctorStatus.APPROVED)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with id: " + doctorId));

        if (doctor.getStatus() != DoctorStatus.APPROVED
                || !doctor.isActive()
                || !doctor.getUser().isEnabled()) {

            throw new ResourceNotFoundException(
                    "Doctor not found with id: " + doctorId);
        }
    }
}
