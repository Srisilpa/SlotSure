package com.slotsure.controller;

import com.slotsure.dto.DoctorResponse;
import com.slotsure.service.DoctorService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoints for browsing approved and active doctors.
 */
@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    /**
     * Lists all approved, active, and enabled doctors, or filters by specialization when provided.
     */
    @GetMapping
    public ResponseEntity<List<DoctorResponse>> getAllDoctors(
            @RequestParam(required = false) String specialization) {
        if (specialization == null) {
            return ResponseEntity.ok(doctorService.getAllApprovedDoctors());
        }
        return ResponseEntity.ok(doctorService.searchDoctorsBySpecialization(specialization));
    }

    /**
     * Returns an individual approved, active, and enabled doctor's public profile.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DoctorResponse> getDoctorById(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getApprovedDoctorById(id));
    }
}
