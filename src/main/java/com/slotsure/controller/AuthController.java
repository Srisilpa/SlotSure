
package com.slotsure.controller;

import com.slotsure.dto.LoginRequest;
import com.slotsure.dto.LoginResponse;
import com.slotsure.dto.RegisterRequest;
import com.slotsure.dto.RegisterResponse;
import com.slotsure.dto.ForgotPasswordRequest;
import com.slotsure.dto.ResetPasswordRequest;
import com.slotsure.dto.PasswordResetResponse;
import com.slotsure.dto.VerifyEmailRequest;
import com.slotsure.dto.ResendEmailOtpRequest;
import com.slotsure.dto.EmailVerificationResponse;

import com.slotsure.service.AuthService;
import com.slotsure.service.PasswordResetService;
import com.slotsure.service.EmailVerificationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for authentication-related endpoints.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final EmailVerificationService emailVerificationService;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService,
            EmailVerificationService emailVerificationService) {

        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.emailVerificationService = emailVerificationService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Verifies a user's email using the OTP sent during registration.
     */
    @PostMapping("/verify-email")
    public ResponseEntity<EmailVerificationResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request) {

        EmailVerificationResponse response =
                emailVerificationService.verifyEmail(
                        request.getEmail(),
                        request.getOtp());

        return ResponseEntity.ok(response);
    }

    /**
     * Sends a new email verification OTP.
     */
    @PostMapping("/resend-email-otp")
    public ResponseEntity<EmailVerificationResponse> resendEmailOtp(
            @Valid @RequestBody ResendEmailOtpRequest request) {

        EmailVerificationResponse response =
                emailVerificationService.resendEmailOtp(
                        request.getEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<PasswordResetResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        PasswordResetResponse response =
                passwordResetService.requestPasswordReset(
                        request.getEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<PasswordResetResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        PasswordResetResponse response =
                passwordResetService.resetPassword(
                        request.getToken(),
                        request.getNewPassword());

        return ResponseEntity.ok(response);
    }
}
