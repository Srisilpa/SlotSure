
package com.slotsure.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.slotsure.dto.AdminAppointmentResponse;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.service.AdminAppointmentService;

@RestController
@RequestMapping("/api/admin/appointments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAppointmentController {

    private final AdminAppointmentService adminAppointmentService;

    public AdminAppointmentController(
            AdminAppointmentService adminAppointmentService) {
        this.adminAppointmentService = adminAppointmentService;
    }

    /**
     * Retrieves all appointments, optionally filtered by date and status.
     */
    @GetMapping
    public ResponseEntity<List<AdminAppointmentResponse>> getAllAppointments(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(required = false)
            AppointmentStatus status) {

        List<AdminAppointmentResponse> appointments =
                adminAppointmentService.getAllAppointments(date, status);

        return ResponseEntity.ok(appointments);
    }

    /**
     * Retrieves an individual appointment by ID.
     */
    @GetMapping("/{appointmentId}")
    public ResponseEntity<AdminAppointmentResponse> getAppointmentById(
            @PathVariable Long appointmentId) {

        AdminAppointmentResponse response =
                adminAppointmentService.getAppointmentById(appointmentId);

        return ResponseEntity.ok(response);
    }
}
