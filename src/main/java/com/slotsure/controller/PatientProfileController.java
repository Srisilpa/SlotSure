package com.slotsure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.DeleteAccountRequest;
import com.slotsure.dto.PatientProfileResponse;
import com.slotsure.dto.PatientProfileUpdateRequest;
import com.slotsure.service.PatientProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/patients/profile")
@PreAuthorize("hasRole('PATIENT')")
public class PatientProfileController {

    private final PatientProfileService patientProfileService;

    public PatientProfileController(
            PatientProfileService patientProfileService) {
        this.patientProfileService = patientProfileService;
    }

    /**
     * Retrieves the authenticated patient's profile.
     */
    @GetMapping
    public ResponseEntity<PatientProfileResponse> getMyProfile() {

        PatientProfileResponse response =
                patientProfileService.getMyProfile();

        return ResponseEntity.ok(response);
    }

    /**
     * Updates the authenticated patient's profile.
     */
    @PutMapping
    public ResponseEntity<PatientProfileResponse> updateMyProfile(
            @Valid @RequestBody PatientProfileUpdateRequest request) {

        PatientProfileResponse response =
                patientProfileService.updateMyProfile(request);

        return ResponseEntity.ok(response);
    }

    /**
     * Soft-deletes the authenticated patient's account.
     */
    @DeleteMapping
    public ResponseEntity<Void> deleteMyAccount(
            @Valid @RequestBody DeleteAccountRequest request) {

        patientProfileService.deleteMyAccount(request.getPassword());

        return ResponseEntity.noContent().build();
    }
}
