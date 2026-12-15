package com.slotsure.dto;

import com.slotsure.entity.DoctorStatus;

/**
 * Response payload returned after an admin approves or rejects a doctor application.
 */
public class DoctorStatusUpdateResponse {

    private Long doctorId;
    private Long userId;
    private String fullName;
    private String email;
    private DoctorStatus status;
    private boolean active;
    private String message;

    public DoctorStatusUpdateResponse() {
    }

    public DoctorStatusUpdateResponse(Long doctorId, Long userId, String fullName, String email,
                                      DoctorStatus status, boolean active, String message) {
        this.doctorId = doctorId;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.status = status;
        this.active = active;
        this.message = message;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public DoctorStatus getStatus() {
        return status;
    }

    public void setStatus(DoctorStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
