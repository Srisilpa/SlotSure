package com.slotsure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.DoctorProfileResponse;
import com.slotsure.dto.DoctorProfileUpdateRequest;
import com.slotsure.service.DoctorProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/doctor/profile")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorProfileController {

    private final DoctorProfileService doctorProfileService;

    public DoctorProfileController(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    @GetMapping
    public ResponseEntity<DoctorProfileResponse> getMyProfile() {
        DoctorProfileResponse response = doctorProfileService.getMyProfile();
        return ResponseEntity.ok(response);
    }

    @PutMapping
    public ResponseEntity<DoctorProfileResponse> updateMyProfile(
            @Valid @RequestBody DoctorProfileUpdateRequest request) {

        DoctorProfileResponse response =
                doctorProfileService.updateMyProfile(request);

        return ResponseEntity.ok(response);
    }
}