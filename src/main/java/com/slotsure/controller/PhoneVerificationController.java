
package com.slotsure.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.PhoneVerificationResponse;
import com.slotsure.dto.VerifyPhoneRequest;
import com.slotsure.service.PhoneVerificationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class PhoneVerificationController {

    private final PhoneVerificationService phoneVerificationService;

    public PhoneVerificationController(
            PhoneVerificationService phoneVerificationService) {

        this.phoneVerificationService = phoneVerificationService;
    }

    /**
     * Verifies the authenticated user's phone number using OTP.
     */
    @PostMapping("/verify-phone")
    public ResponseEntity<PhoneVerificationResponse> verifyPhone(
            @Valid @RequestBody VerifyPhoneRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        PhoneVerificationResponse response =
                phoneVerificationService.verifyPhone(
                        email,
                        request.getOtp()
                );

        return ResponseEntity.ok(response);
    }

    /**
     * Sends or resends the authenticated user's phone verification OTP.
     */
    @PostMapping("/resend-phone-otp")
    public ResponseEntity<PhoneVerificationResponse> resendPhoneOtp(
            Authentication authentication) {

        String email = authentication.getName();

        PhoneVerificationResponse response =
                phoneVerificationService.resendPhoneOtp(email);

        return ResponseEntity.ok(response);
    }
}
