
package com.slotsure.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.DoctorAppointmentResponse;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.service.AppointmentService;

@RestController
@RequestMapping("/api/doctor/appointments")
public class DoctorAppointmentController {

    private final AppointmentService appointmentService;

    public DoctorAppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /**
     * Retrieves appointments belonging to the authenticated doctor,
     * optionally filtered by date and status.
     */
    @GetMapping
    public ResponseEntity<List<DoctorAppointmentResponse>> getDoctorAppointments(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) AppointmentStatus status) {

        List<DoctorAppointmentResponse> appointments =
                appointmentService.getDoctorAppointments(date, status);

        return ResponseEntity.ok(appointments);
    }

    /**
     * Marks an appointment as completed.
     */
    @PatchMapping("/{appointmentId}/complete")
    public ResponseEntity<DoctorAppointmentResponse> completeAppointment(
            @PathVariable Long appointmentId) {

        DoctorAppointmentResponse response =
                appointmentService.completeAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }
    /**
     * Accepts an appointment belonging to the authenticated doctor.
     */
    @PatchMapping("/{appointmentId}/accept")
    public ResponseEntity<DoctorAppointmentResponse> acceptAppointment(
            @PathVariable Long appointmentId) {

        DoctorAppointmentResponse response =
                appointmentService.acceptAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }

    /**
     * Rejects an appointment belonging to the authenticated doctor.
     */
    @PatchMapping("/{appointmentId}/reject")
    public ResponseEntity<DoctorAppointmentResponse> rejectAppointment(
            @PathVariable Long appointmentId) {

        DoctorAppointmentResponse response =
                appointmentService.rejectAppointment(appointmentId);

        return ResponseEntity.ok(response);
    }
}
