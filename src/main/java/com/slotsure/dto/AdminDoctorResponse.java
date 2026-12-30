
package com.slotsure.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.slotsure.entity.DoctorStatus;

/**
 * Response DTO containing doctor information for admin management.
 */
public class AdminDoctorResponse {

    private Long doctorId;
    private Long userId;
    private String fullName;
    private String email;
    private String specialization;
    private String qualification;
    private Integer experience;
    private BigDecimal consultationFee;
    private DoctorStatus status;
    private boolean active;
    private boolean enabled;
    private boolean emailVerified;
    private LocalDateTime createdAt;

    public AdminDoctorResponse(
            Long doctorId,
            Long userId,
            String fullName,
            String email,
            String specialization,
            String qualification,
            Integer experience,
            BigDecimal consultationFee,
            DoctorStatus status,
            boolean active,
            boolean enabled,
            boolean emailVerified,
            LocalDateTime createdAt) {

        this.doctorId = doctorId;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experience = experience;
        this.consultationFee = consultationFee;
        this.status = status;
        this.active = active;
        this.enabled = enabled;
        this.emailVerified = emailVerified;
        this.createdAt = createdAt;
    }

    public Long getDoctorId() { return doctorId; }
    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getSpecialization() { return specialization; }
    public String getQualification() { return qualification; }
    public Integer getExperience() { return experience; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public DoctorStatus getStatus() { return status; }
    public boolean isActive() { return active; }
    public boolean isEnabled() { return enabled; }
    public boolean isEmailVerified() { return emailVerified; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
