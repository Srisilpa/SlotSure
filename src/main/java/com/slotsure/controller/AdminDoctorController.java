package com.slotsure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.AdminDoctorResponse;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.service.AdminDoctorService;

/**
 * Admin-only endpoints for managing doctor information.
 */
@RestController
@RequestMapping("/api/admin/doctors")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDoctorController {

    private final AdminDoctorService adminDoctorService;

    public AdminDoctorController(AdminDoctorService adminDoctorService) {
        this.adminDoctorService = adminDoctorService;
    }

    @GetMapping
    public ResponseEntity<List<AdminDoctorResponse>> getAllDoctors(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) DoctorStatus status) {

        return ResponseEntity.ok(
                adminDoctorService.getAllDoctors(search, status));
    }

    @GetMapping("/manage/{doctorId}")
    public ResponseEntity<AdminDoctorResponse> getDoctorById(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                adminDoctorService.getDoctorById(doctorId));
    }

    /**
     * Soft-deletes a doctor account while preserving appointment history.
     */
    @DeleteMapping("/{doctorId}")
    public ResponseEntity<Void> deleteDoctor(
            @PathVariable Long doctorId) {

        adminDoctorService.deleteDoctor(doctorId);

        return ResponseEntity.noContent().build();
    }
}
