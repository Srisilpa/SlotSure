
package com.slotsure.repository;

import java.util.List;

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
	 * Checks whether a doctor already has a booked appointment for the specified
	 * date and start time.
	 */
	boolean existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatus(Long doctorId, LocalDate appointmentDate,
			LocalTime startTime, AppointmentStatus status);
	boolean existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatusIn(
	        Long doctorId,
	        LocalDate appointmentDate,
	        LocalTime startTime,
	        List<AppointmentStatus> statuses
	);

	/**
	 * Retrieves all appointments belonging to a patient, ordered by appointment
	 * date and start time.
	 */
	List<Appointment> findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(Long patientId);

	/**
	 * Retrieves appointments belonging to a patient with a specific status, ordered
	 * by appointment date and start time.
	 */
	List<Appointment> findByPatient_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(Long patientId,
			AppointmentStatus status);

	/**
	 * Retrieves all appointments belonging to a doctor, ordered by appointment date
	 * and start time.
	 */
	List<Appointment> findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(Long doctorId);

	/**
	 * Retrieves appointments belonging to a doctor on a specific date, ordered by
	 * appointment start time.
	 */
	List<Appointment> findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(Long doctorId, LocalDate appointmentDate);

	/**
	 * Retrieves appointments belonging to a doctor with a specific status, ordered
	 * by appointment date and start time.
	 */
	List<Appointment> findByDoctor_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(Long doctorId,
			AppointmentStatus status);

	/**
	 * Retrieves appointments belonging to a doctor on a specific date with a
	 * specific status, ordered by appointment start time.
	 */
	List<Appointment> findByDoctor_IdAndAppointmentDateAndStatusOrderByStartTimeAsc(Long doctorId,
			LocalDate appointmentDate, AppointmentStatus status);
	long countByStatus(AppointmentStatus status);
	/**
	 * Retrieves all appointments for admin, ordered by date and time.
	 */
	List<Appointment> findAllByOrderByAppointmentDateDescStartTimeDesc();

	/**
	 * Retrieves all appointments on a specific date.
	 */
	List<Appointment> findByAppointmentDateOrderByStartTimeAsc(LocalDate appointmentDate);

	/**
	 * Retrieves all appointments with a specific status.
	 */
	List<Appointment> findByStatusOrderByAppointmentDateDescStartTimeDesc(
	        AppointmentStatus status);

	/**
	 * Retrieves appointments on a specific date with a specific status.
	 */
	List<Appointment> findByAppointmentDateAndStatusOrderByStartTimeAsc(
	        LocalDate appointmentDate,
	        AppointmentStatus status);
}
