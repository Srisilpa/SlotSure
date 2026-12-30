
package com.slotsure.dto;

import java.time.LocalDateTime;

/**
 * Response DTO containing patient information for admin management.
 */
public class AdminPatientResponse {

    private Long patientId;
    private Long userId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private boolean enabled;
    private boolean emailVerified;
    private LocalDateTime createdAt;

    public AdminPatientResponse(
            Long patientId,
            Long userId,
            String fullName,
            String email,
            String phoneNumber,
            boolean enabled,
            boolean emailVerified,
            LocalDateTime createdAt) {

        this.patientId = patientId;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.enabled = enabled;
        this.emailVerified = emailVerified;
        this.createdAt = createdAt;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
