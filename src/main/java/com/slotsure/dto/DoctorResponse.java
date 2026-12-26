
package com.slotsure.dto;

import java.math.BigDecimal;

/**
 * Response DTO containing publicly visible doctor information.
 */
public class DoctorResponse {

    private Long id;
    private String fullName;
    private String specialization;
    private String qualification;
    private Integer experience;
    private BigDecimal consultationFee;

    public DoctorResponse() {
    }

    public DoctorResponse(
            Long id,
            String fullName,
            String specialization,
            String qualification,
            Integer experience,
            BigDecimal consultationFee) {

        this.id = id;
        this.fullName = fullName;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experience = experience;
        this.consultationFee = consultationFee;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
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
}
