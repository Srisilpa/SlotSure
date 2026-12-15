package com.slotsure.dto;

import com.slotsure.entity.DoctorStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Safe representation of a doctor's profile and application details for admin review.
 */
public class DoctorApplicationResponse {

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
    private LocalDateTime createdAt;

    public DoctorApplicationResponse() {
    }

    public DoctorApplicationResponse(Long doctorId, Long userId, String fullName, String email,
                                     String specialization, String qualification, Integer experience,
                                     BigDecimal consultationFee, DoctorStatus status, boolean active,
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
        this.createdAt = createdAt;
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

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public Integer getExperience() {
        return experience;
    }

    public void setExperience(Integer experience) {
        this.experience = experience;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
