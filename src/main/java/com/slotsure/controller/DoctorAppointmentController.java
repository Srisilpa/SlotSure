
package com.slotsure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.DoctorAppointmentResponse;
import com.slotsure.service.AppointmentService;

/**
 * REST endpoints for doctors to manage appointments.
 */
@RestController
@RequestMapping("/api/doctor/appointments")
public class DoctorAppointmentController {

    private final AppointmentService appointmentService;

    public DoctorAppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /**
     * Retrieves all appointments belonging to the authenticated doctor.
     */
    @GetMapping
    public ResponseEntity<List<DoctorAppointmentResponse>> getDoctorAppointments() {

        List<DoctorAppointmentResponse> appointments =
                appointmentService.getDoctorAppointments();

        return ResponseEntity.ok(appointments);
    }
}
