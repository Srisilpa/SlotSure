
package com.slotsure.repository;

import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing appointments.
 */
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /**
     * Checks whether a doctor already has a booked appointment
     * for the specified date and start time.
     */
    boolean existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatus(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime startTime,
            AppointmentStatus status
    );
}
