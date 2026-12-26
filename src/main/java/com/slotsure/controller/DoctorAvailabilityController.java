package com.slotsure.controller;

import com.slotsure.dto.DoctorAvailabilityRequest;
import com.slotsure.dto.DoctorAvailabilityResponse;
import com.slotsure.service.DoctorAvailabilityService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for approved doctors to manage their own availability windows.
 */
@RestController
@RequestMapping("/api/doctor/availability")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    public DoctorAvailabilityController(DoctorAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PostMapping
    public ResponseEntity<DoctorAvailabilityResponse> addAvailability(
            Authentication authentication,
            @Valid @RequestBody DoctorAvailabilityRequest request) {
        DoctorAvailabilityResponse response = availabilityService.addAvailability(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DoctorAvailabilityResponse>> getMyAvailabilities(Authentication authentication) {
        return ResponseEntity.ok(availabilityService.getMyAvailabilities(authentication.getName()));
    }

    @GetMapping("/dates")
    public ResponseEntity<List<LocalDate>> getMyAvailableDates(Authentication authentication) {
        return ResponseEntity.ok(availabilityService.getMyAvailableDates(authentication.getName()));
    }

    @GetMapping("/{date}")
    public ResponseEntity<List<DoctorAvailabilityResponse>> getMyAvailabilityByDate(
            Authentication authentication,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(availabilityService.getMyAvailabilityByDate(authentication.getName(), date));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DoctorAvailabilityResponse> updateAvailability(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody DoctorAvailabilityRequest request) {
        return ResponseEntity.ok(availabilityService.updateAvailability(authentication.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteAvailability(
            Authentication authentication,
            @PathVariable Long id) {
        availabilityService.deleteAvailability(authentication.getName(), id);
        return ResponseEntity.ok(Map.of(
                "id", id,
                "message", "Availability deleted successfully"
        ));
    }
}
