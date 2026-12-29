package com.slotsure.dto;

import java.math.BigDecimal;

import com.slotsure.entity.DoctorStatus;

/**
 * Response DTO containing the authenticated doctor's profile information.
 */
public class DoctorProfileResponse {

    private Long id;
    private String fullName;
    private String email;
    private String specialization;
    private String qualification;
    private Integer experience;
    private BigDecimal consultationFee;
    private DoctorStatus status;
    private boolean active;

    public DoctorProfileResponse() {
    }

    public DoctorProfileResponse(
            Long id,
            String fullName,
            String email,
            String specialization,
            String qualification,
            Integer experience,
            BigDecimal consultationFee,
            DoctorStatus status,
            boolean active) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experience = experience;
        this.consultationFee = consultationFee;
        this.status = status;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getSpecialization() {
        return specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public Integer getExperience() {
        return experience;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public DoctorStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return active;
    }
}