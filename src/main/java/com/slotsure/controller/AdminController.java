package com.slotsure.controller;

import com.slotsure.dto.DoctorApplicationResponse;
import com.slotsure.dto.DoctorStatusUpdateResponse;
import com.slotsure.service.AdminService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only endpoints for reviewing and approving/rejecting doctor applications.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/doctors/pending")
    public ResponseEntity<List<DoctorApplicationResponse>> getPendingDoctors() {
        return ResponseEntity.ok(adminService.getPendingDoctors());
    }

    @GetMapping("/doctors/{doctorId}")
    public ResponseEntity<DoctorApplicationResponse> getDoctorApplication(@PathVariable Long doctorId) {
        return ResponseEntity.ok(adminService.getDoctorApplication(doctorId));
    }

    @PatchMapping("/doctors/{doctorId}/approve")
    public ResponseEntity<DoctorStatusUpdateResponse> approveDoctor(@PathVariable Long doctorId) {
        return ResponseEntity.ok(adminService.approveDoctor(doctorId));
    }

    @PatchMapping("/doctors/{doctorId}/reject")
    public ResponseEntity<DoctorStatusUpdateResponse> rejectDoctor(@PathVariable Long doctorId) {
        return ResponseEntity.ok(adminService.rejectDoctor(doctorId));
    }
}
