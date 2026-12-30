
package com.slotsure.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.slotsure.entity.AppointmentStatus;

/**
 * Response DTO containing appointment details for admin.
 */
public class AdminAppointmentResponse {

    private Long appointmentId;

    private Long patientId;
    private String patientName;
    private String patientEmail;
    private String patientPhoneNumber;

    private Long doctorId;
    private String doctorName;
    private String specialization;

    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;

    private AppointmentStatus status;
    private BigDecimal consultationFee;
    private LocalDateTime createdAt;

    public AdminAppointmentResponse(
            Long appointmentId,
            Long patientId,
            String patientName,
            String patientEmail,
            String patientPhoneNumber,
            Long doctorId,
            String doctorName,
            String specialization,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            AppointmentStatus status,
            BigDecimal consultationFee,
            LocalDateTime createdAt) {

        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientEmail = patientEmail;
        this.patientPhoneNumber = patientPhoneNumber;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.specialization = specialization;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.consultationFee = consultationFee;
        this.createdAt = createdAt;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getPatientEmail() {
        return patientEmail;
    }

    public String getPatientPhoneNumber() {
        return patientPhoneNumber;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
