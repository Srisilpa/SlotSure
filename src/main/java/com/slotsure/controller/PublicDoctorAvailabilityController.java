
package com.slotsure.controller;

import com.slotsure.dto.AvailableTimeSlotResponse;
import com.slotsure.exception.BadRequestException;
import com.slotsure.service.PublicDoctorAvailabilityService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/doctors/{doctorId}/availability")
public class PublicDoctorAvailabilityController {

    private final PublicDoctorAvailabilityService availabilityService;

    public PublicDoctorAvailabilityController(
            PublicDoctorAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    /**
     * Returns available dates for a doctor.
     */
    @GetMapping("/dates")
    public ResponseEntity<List<LocalDate>> getAvailableDates(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                availabilityService.getAvailableDates(doctorId));
    }

    /**
     * Returns generated time slots for a doctor on a particular date.
     */
    @GetMapping("/{date}")
    public ResponseEntity<List<AvailableTimeSlotResponse>> getAvailableSlots(
            @PathVariable Long doctorId,
            @PathVariable String date) {

        LocalDate parsedDate;

        try {
            parsedDate = LocalDate.parse(date);
        } catch (DateTimeParseException ex) {
            throw new BadRequestException(
                    "Invalid date format. Use yyyy-MM-dd");
        }

        return ResponseEntity.ok(
                availabilityService.getAvailableSlots(
                        doctorId, parsedDate));
    }
}
