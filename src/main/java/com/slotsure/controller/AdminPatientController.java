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
import org.springframework.web.bind.annotation.PatchMapping;

import com.slotsure.dto.AdminPatientResponse;
import com.slotsure.service.AdminPatientService;

/**
 * Admin-only endpoints for managing patient information.
 */
@RestController
@RequestMapping("/api/admin/patients")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPatientController {

    private final AdminPatientService adminPatientService;

    public AdminPatientController(AdminPatientService adminPatientService) {
        this.adminPatientService = adminPatientService;
    }

    @GetMapping
    public ResponseEntity<List<AdminPatientResponse>> getAllPatients(
            @RequestParam(required = false) String search) {

        return ResponseEntity.ok(
                adminPatientService.getAllPatients(search));
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<AdminPatientResponse> getPatientById(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.getPatientById(patientId));
    }

    @PatchMapping("/{patientId}/disable")
    public ResponseEntity<AdminPatientResponse> disablePatient(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.disablePatient(patientId));
    }

    @PatchMapping("/{patientId}/enable")
    public ResponseEntity<AdminPatientResponse> enablePatient(
            @PathVariable Long patientId) {

        return ResponseEntity.ok(
                adminPatientService.enablePatient(patientId));
    }

    /**
     * Soft-deletes a patient account while preserving appointment history.
     */
    @DeleteMapping("/{patientId}")
    public ResponseEntity<Void> deletePatient(
            @PathVariable Long patientId) {

        adminPatientService.deletePatient(patientId);

        return ResponseEntity.noContent().build();
    }
}
