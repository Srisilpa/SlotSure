
package com.slotsure.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminAppointmentResponse;
import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.AppointmentRepository;

@Service
public class AdminAppointmentService {

    private final AppointmentRepository appointmentRepository;

    public AdminAppointmentService(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    /**
     * Retrieves all appointments, optionally filtered by date and status.
     */
    @Transactional(readOnly = true)
    public List<AdminAppointmentResponse> getAllAppointments(
            LocalDate date, AppointmentStatus status) {

        List<Appointment> appointments;

        if (date != null && status != null) {
            appointments = appointmentRepository
                    .findByAppointmentDateAndStatusOrderByStartTimeAsc(date, status);

        } else if (date != null) {
            appointments = appointmentRepository
                    .findByAppointmentDateOrderByStartTimeAsc(date);

        } else if (status != null) {
            appointments = appointmentRepository
                    .findByStatusOrderByAppointmentDateDescStartTimeDesc(status);

        } else {
            appointments = appointmentRepository
                    .findAllByOrderByAppointmentDateDescStartTimeDesc();
        }

        return appointments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Retrieves an individual appointment by ID.
     */
    @Transactional(readOnly = true)
    public AdminAppointmentResponse getAppointmentById(Long appointmentId) {

        if (appointmentId == null || appointmentId <= 0) {
            throw new BadRequestException("Valid appointment ID is required");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Appointment not found"));

        return mapToResponse(appointment);
    }

    /**
     * Converts an Appointment entity into an admin response.
     */
    private AdminAppointmentResponse mapToResponse(Appointment appointment) {

        return new AdminAppointmentResponse(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getUser().getFullName(),
                appointment.getPatient().getUser().getEmail(),
                appointment.getPatient().getPhoneNumber(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getUser().getFullName(),
                appointment.getDoctor().getSpecialization(),
                appointment.getAppointmentDate(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getStatus(),
                appointment.getConsultationFee(),
                appointment.getCreatedAt()
        );
    }
}
