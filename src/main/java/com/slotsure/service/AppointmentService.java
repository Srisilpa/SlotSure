
package com.slotsure.service;

import com.slotsure.dto.AppointmentBookingRequest;
import com.slotsure.dto.AppointmentResponse;
import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Patient;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ConflictException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.AppointmentRepository;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;
import com.slotsure.dto.DoctorAppointmentResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;

@Service
public class AppointmentService {

	private static final Logger logger = LoggerFactory.getLogger(AppointmentService.class);
	private final AppointmentRepository appointmentRepository;
	private final PatientRepository patientRepository;
	private final DoctorRepository doctorRepository;
	private final DoctorAvailabilityRepository availabilityRepository;
	private final EmailService emailService;

	public AppointmentService(
	        AppointmentRepository appointmentRepository,
	        PatientRepository patientRepository,
	        DoctorRepository doctorRepository,
	        DoctorAvailabilityRepository availabilityRepository,
	        EmailService emailService) {

	    this.appointmentRepository = appointmentRepository;
	    this.patientRepository = patientRepository;
	    this.doctorRepository = doctorRepository;
	    this.availabilityRepository = availabilityRepository;
	    this.emailService = emailService;
	}

	/**
	 * Books an appointment for the currently authenticated patient.
	 */
	@Transactional
	public AppointmentResponse bookAppointment(AppointmentBookingRequest request) {

		if (request == null) {
			throw new BadRequestException("Booking request is required");
		}

		if (request.getDoctorId() == null || request.getDoctorId() <= 0) {
			throw new BadRequestException("Valid doctor ID is required");
		}

		if (request.getAppointmentDate() == null) {
			throw new BadRequestException("Appointment date is required");
		}

		if (request.getStartTime() == null) {
			throw new BadRequestException("Appointment start time is required");
		}

		// Capture the current date and time once.
		LocalDateTime now = LocalDateTime.now();
		LocalDate today = now.toLocalDate();
		LocalTime currentTime = now.toLocalTime();

		// Identify the authenticated patient.
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_PATIENT"))) {

			throw new AccessDeniedException("Only authenticated patients can book appointments");
		}

		String email = authentication.getName();

		Patient patient = patientRepository.findByUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

		// Verify that the doctor is publicly available.
		Doctor doctor = doctorRepository.findApprovedAndActiveDoctorById(request.getDoctorId(), DoctorStatus.APPROVED)
				.orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

		// Reject past appointment dates.
		LocalDate appointmentDate = request.getAppointmentDate();

		if (appointmentDate.isBefore(today)) {
			throw new BadRequestException("Appointments cannot be booked for past dates");
		}

		/*
		 * Lock all availability records belonging to this doctor on the selected date.
		 */
		List<DoctorAvailability> availabilities = availabilityRepository
				.findAndLockByDoctorIdAndAvailableDate(doctor.getId(), appointmentDate);

		if (availabilities.isEmpty()) {
			throw new BadRequestException("Doctor is not available on the selected date");
		}

		// Verify that the requested start time is a valid generated slot.
		LocalTime requestedStart = request.getStartTime();
		LocalTime requestedEnd = null;

		for (DoctorAvailability availability : availabilities) {

			LocalTime currentSlotTime = availability.getStartTime();
			LocalTime availabilityEnd = availability.getEndTime();

			int duration = availability.getSlotDurationMinutes();

			while (true) {

				LocalTime slotEnd = currentSlotTime.plusMinutes(duration);

				if (slotEnd.isAfter(availabilityEnd)) {
					break;
				}

				if (currentSlotTime.equals(requestedStart)) {
					requestedEnd = slotEnd;
					break;
				}

				currentSlotTime = slotEnd;
			}

			if (requestedEnd != null) {
				break;
			}
		}

		if (requestedEnd == null) {
			throw new BadRequestException("Selected time is not a valid appointment slot");
		}

		// Reject slots that have already passed today.
		if (appointmentDate.equals(today) && !requestedStart.isAfter(currentTime)) {

			throw new BadRequestException("Cannot book an appointment for a past time");
		}

		// Check whether another patient has already booked this slot.
		boolean alreadyBooked =
		        appointmentRepository.existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatusIn(
		                doctor.getId(),
		                request.getAppointmentDate(),
		                request.getStartTime(),
		                List.of(AppointmentStatus.BOOKED, AppointmentStatus.ACCEPTED)
		        );
		if (alreadyBooked) {
			throw new ConflictException("This appointment slot has already been booked");
		}

		// Create and save the appointment.
		Appointment appointment = new Appointment();

		appointment.setPatient(patient);
		appointment.setDoctor(doctor);
		appointment.setAppointmentDate(appointmentDate);
		appointment.setStartTime(requestedStart);
		appointment.setEndTime(requestedEnd);
		appointment.setStatus(AppointmentStatus.BOOKED);
		appointment.setConsultationFee(doctor.getConsultationFee());

		Appointment savedAppointment;

		try {
			savedAppointment = appointmentRepository.saveAndFlush(appointment);

		} catch (DataIntegrityViolationException ex) {

			Throwable cause = ex;

			while (cause != null) {

				if (cause instanceof ConstraintViolationException constraintException) {

					if ("uk_doctor_booked_slot".equalsIgnoreCase(constraintException.getConstraintName())) {

						throw new ConflictException("This appointment slot has already been booked");
					}

					break;
				}

				cause = cause.getCause();
			}

			throw ex;
		}

		// Send booking confirmation email to the patient.
		String patientEmail = patient.getUser().getEmail();

		String emailSubject = "SlotSure - Appointment Booking Confirmation";

		String emailBody = String.format(
		        """
		        Hello %s,

		        Your appointment has been successfully booked!

		        Appointment Details:
		        Appointment ID: %d
		        Doctor: %s
		        Specialization: %s
		        Date: %s
		        Start Time: %s
		        End Time: %s
		        Consultation Fee: Rs. %s
		        Status: %s

		        Thank you for choosing SlotSure.

		        Regards,
		        SlotSure Team
		        """,
		        patient.getUser().getFullName(),
		        savedAppointment.getId(),
		        doctor.getUser().getFullName(),
		        doctor.getSpecialization(),
		        savedAppointment.getAppointmentDate(),
		        savedAppointment.getStartTime(),
		        savedAppointment.getEndTime(),
		        savedAppointment.getConsultationFee(),
		        savedAppointment.getStatus()
		);

		try {
		    emailService.sendEmail(patientEmail, emailSubject, emailBody);
		} catch (MailException ex) {
		    logger.error(
		            "Appointment {} was booked, but confirmation email could not be sent to {}",
		            savedAppointment.getId(),
		            patientEmail,
		            ex
		    );
		}

		// Return appointment details.
		return new AppointmentResponse(
		        savedAppointment.getId(),
		        doctor.getId(),
		        doctor.getUser().getFullName(),
		        doctor.getSpecialization(),
		        savedAppointment.getAppointmentDate(),
		        savedAppointment.getStartTime(),
		        savedAppointment.getEndTime(),
		        savedAppointment.getStatus(),
		        savedAppointment.getConsultationFee(),
		        savedAppointment.getCreatedAt()
		);
	}

	/**
	 * Retrieves appointments belonging to the currently authenticated patient.
	 * Optionally filters appointments by status.
	 */
	@Transactional(readOnly = true)
	public List<AppointmentResponse> getMyAppointments(AppointmentStatus status) {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_PATIENT"))) {

			throw new AccessDeniedException("Only authenticated patients can view appointments");
		}

		String email = authentication.getName();

		Patient patient = patientRepository.findByUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

		List<Appointment> appointments;

		if (status == null) {
			appointments = appointmentRepository
					.findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(patient.getId());
		} else {
			appointments = appointmentRepository
					.findByPatient_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(patient.getId(), status);
		}

		return appointments.stream()
				.map(appointment -> new AppointmentResponse(appointment.getId(), appointment.getDoctor().getId(),
						appointment.getDoctor().getUser().getFullName(), appointment.getDoctor().getSpecialization(),
						appointment.getAppointmentDate(), appointment.getStartTime(), appointment.getEndTime(),
						appointment.getStatus(), appointment.getConsultationFee(), appointment.getCreatedAt()))
				.toList();
	}

	/**
	 * Cancels an appointment belonging to the currently authenticated patient.
	 */
	@Transactional
	public AppointmentResponse cancelAppointment(Long appointmentId) {

		if (appointmentId == null || appointmentId <= 0) {
			throw new BadRequestException("Valid appointment ID is required");
		}

		// Identify the authenticated patient.
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_PATIENT"))) {

			throw new AccessDeniedException("Only authenticated patients can cancel appointments");
		}

		String email = authentication.getName();

		Patient patient = patientRepository.findByUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

		// Find the appointment.
		Appointment appointment = appointmentRepository.findById(appointmentId)
				.orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

		// Ensure the appointment belongs to the authenticated patient.
		if (!appointment.getPatient().getId().equals(patient.getId())) {
			throw new ResourceNotFoundException("Appointment not found");
		}

		// Only booked appointments can be cancelled.
		if (appointment.getStatus() != AppointmentStatus.BOOKED
		        && appointment.getStatus() != AppointmentStatus.ACCEPTED) {
		    throw new ConflictException("Only booked or accepted appointments can be cancelled");
		}

		// Update appointment status.
		appointment.setStatus(AppointmentStatus.CANCELLED);

		Appointment savedAppointment = appointmentRepository.saveAndFlush(appointment);

		Doctor doctor = savedAppointment.getDoctor();

		// Send cancellation confirmation email to the patient.
		String patientEmail = savedAppointment.getPatient().getUser().getEmail();

		String emailSubject = "SlotSure - Appointment Cancellation Confirmation";

		String emailBody = String.format(
		        """
		        Hello %s,

		        Your appointment has been successfully cancelled.

		        Appointment Details:
		        Appointment ID: %d
		        Doctor: %s
		        Specialization: %s
		        Date: %s
		        Start Time: %s
		        End Time: %s
		        Consultation Fee: Rs. %s
		        Status: %s

		        Thank you for choosing SlotSure.

		        Regards,
		        SlotSure Team
		        """,
		        savedAppointment.getPatient().getUser().getFullName(),
		        savedAppointment.getId(),
		        doctor.getUser().getFullName(),
		        doctor.getSpecialization(),
		        savedAppointment.getAppointmentDate(),
		        savedAppointment.getStartTime(),
		        savedAppointment.getEndTime(),
		        savedAppointment.getConsultationFee(),
		        savedAppointment.getStatus()
		);

		try {
		    emailService.sendEmail(patientEmail, emailSubject, emailBody);
		} catch (MailException ex) {
		    logger.error(
		            "Appointment {} was cancelled, but cancellation email could not be sent to {}",
		            savedAppointment.getId(),
		            patientEmail,
		            ex
		    );
		}

		return new AppointmentResponse(
		        savedAppointment.getId(),
		        doctor.getId(),
		        doctor.getUser().getFullName(),
		        doctor.getSpecialization(),
		        savedAppointment.getAppointmentDate(),
		        savedAppointment.getStartTime(),
		        savedAppointment.getEndTime(),
		        savedAppointment.getStatus(),
		        savedAppointment.getConsultationFee(),
		        savedAppointment.getCreatedAt()
		);
	}

	/**
	 * Retrieves appointments belonging to the currently authenticated doctor.
	 * Optionally filters appointments by date and status.
	 */
	@Transactional(readOnly = true)
	public List<DoctorAppointmentResponse> getDoctorAppointments(LocalDate date, AppointmentStatus status) {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_DOCTOR"))) {

			throw new AccessDeniedException("Only authenticated doctors can view appointments");
		}

		String email = authentication.getName();

		Doctor doctor = doctorRepository.findWithUserByUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

		List<Appointment> appointments;

		if (date != null && status != null) {
			appointments = appointmentRepository
					.findByDoctor_IdAndAppointmentDateAndStatusOrderByStartTimeAsc(doctor.getId(), date, status);

		} else if (date != null) {
			appointments = appointmentRepository.findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(doctor.getId(),
					date);

		} else if (status != null) {
			appointments = appointmentRepository
					.findByDoctor_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(doctor.getId(), status);

		} else {
			appointments = appointmentRepository.findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(doctor.getId());
		}

		return appointments.stream()
				.map(appointment -> new DoctorAppointmentResponse(appointment.getId(), appointment.getPatient().getId(),
						appointment.getPatient().getUser().getFullName(), appointment.getPatient().getUser().getEmail(),
						appointment.getPatient().getPhoneNumber(), appointment.getAppointmentDate(),
						appointment.getStartTime(), appointment.getEndTime(), appointment.getStatus(),
						appointment.getConsultationFee(), appointment.getCreatedAt()))
				.toList();
	}

/**
 * Accepts a booked appointment belonging to the authenticated doctor.
 */
@Transactional
public DoctorAppointmentResponse acceptAppointment(Long appointmentId) {

    if (appointmentId == null || appointmentId <= 0) {
        throw new BadRequestException("Valid appointment ID is required");
    }

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

    if (authentication == null || !authentication.isAuthenticated()
            || authentication.getAuthorities().stream()
                    .noneMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"))) {
        throw new AccessDeniedException("Only authenticated doctors can accept appointments");
    }

    Doctor doctor = doctorRepository.findWithUserByUserEmail(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

    Appointment appointment = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

    if (!appointment.getDoctor().getId().equals(doctor.getId())) {
        throw new ResourceNotFoundException("Appointment not found");
    }

    if (appointment.getStatus() != AppointmentStatus.BOOKED) {
        throw new ConflictException("Only booked appointments can be accepted");
    }

    appointment.setStatus(AppointmentStatus.ACCEPTED);

    Appointment saved = appointmentRepository.saveAndFlush(appointment);
    String patientEmail = saved.getPatient().getUser().getEmail();

    String subject = "SlotSure - Appointment Acceptance Confirmation";

    String body = String.format(
            """
            Hello %s,

            Good news! Your appointment has been accepted by the doctor.

            Appointment Details:
            Appointment ID: %d
            Doctor: %s
            Specialization: %s
            Date: %s
            Start Time: %s
            End Time: %s
            Status: %s

            Thank you for choosing SlotSure.

            Regards,
            SlotSure Team
            """,
            saved.getPatient().getUser().getFullName(),
            saved.getId(),
            doctor.getUser().getFullName(),
            doctor.getSpecialization(),
            saved.getAppointmentDate(),
            saved.getStartTime(),
            saved.getEndTime(),
            saved.getStatus()
    );

    try {
        emailService.sendEmail(patientEmail, subject, body);
    } catch (MailException ex) {
        logger.error(
                "Appointment {} was accepted, but acceptance email could not be sent to {}",
                saved.getId(),
                patientEmail,
                ex
        );
    }

    return new DoctorAppointmentResponse(
            saved.getId(),
            saved.getPatient().getId(),
            saved.getPatient().getUser().getFullName(),
            saved.getPatient().getUser().getEmail(),
            saved.getPatient().getPhoneNumber(),
            saved.getAppointmentDate(),
            saved.getStartTime(),
            saved.getEndTime(),
            saved.getStatus(),
            saved.getConsultationFee(),
            saved.getCreatedAt()
    );
}

/**
 * Rejects a booked appointment belonging to the authenticated doctor.
 */
@Transactional
public DoctorAppointmentResponse rejectAppointment(Long appointmentId) {

    if (appointmentId == null || appointmentId <= 0) {
        throw new BadRequestException("Valid appointment ID is required");
    }

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

    if (authentication == null || !authentication.isAuthenticated()
            || authentication.getAuthorities().stream()
                    .noneMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"))) {
        throw new AccessDeniedException("Only authenticated doctors can reject appointments");
    }

    Doctor doctor = doctorRepository.findWithUserByUserEmail(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

    Appointment appointment = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

    if (!appointment.getDoctor().getId().equals(doctor.getId())) {
        throw new ResourceNotFoundException("Appointment not found");
    }

    if (appointment.getStatus() != AppointmentStatus.BOOKED) {
        throw new ConflictException("Only booked appointments can be rejected");
    }

    appointment.setStatus(AppointmentStatus.REJECTED);

    Appointment saved = appointmentRepository.saveAndFlush(appointment);

    String patientEmail = saved.getPatient().getUser().getEmail();

    String subject = "SlotSure - Appointment Rejection Notification";

    String body = String.format(
            """
            Hello %s,

            We regret to inform you that your appointment has been rejected by the doctor.

            Appointment Details:
            Appointment ID: %d
            Doctor: %s
            Specialization: %s
            Date: %s
            Start Time: %s
            End Time: %s
            Status: %s

            You may book another available slot.

            Regards,
            SlotSure Team
            """,
            saved.getPatient().getUser().getFullName(),
            saved.getId(),
            doctor.getUser().getFullName(),
            doctor.getSpecialization(),
            saved.getAppointmentDate(),
            saved.getStartTime(),
            saved.getEndTime(),
            saved.getStatus()
    );

    try {
        emailService.sendEmail(patientEmail, subject, body);
    } catch (MailException ex) {
        logger.error(
                "Appointment {} was rejected, but rejection email could not be sent to {}",
                saved.getId(),
                patientEmail,
                ex
        );
    }

    return new DoctorAppointmentResponse(
            saved.getId(),
            saved.getPatient().getId(),
            saved.getPatient().getUser().getFullName(),
            patientEmail,
            saved.getPatient().getPhoneNumber(),
            saved.getAppointmentDate(),
            saved.getStartTime(),
            saved.getEndTime(),
            saved.getStatus(),
            saved.getConsultationFee(),
            saved.getCreatedAt()
    );
}


	/**
	 * Marks an appointment as completed by the doctor who owns it.
	 */
	@Transactional
	public DoctorAppointmentResponse completeAppointment(Long appointmentId) {

		// Validate appointment ID.
		if (appointmentId == null || appointmentId <= 0) {
			throw new BadRequestException("Valid appointment ID is required");
		}

		// Identify the authenticated doctor.
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_DOCTOR"))) {

			throw new AccessDeniedException("Only authenticated doctors can complete appointments");
		}

		String email = authentication.getName();

		Doctor doctor = doctorRepository.findWithUserByUserEmail(email)
				.orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));

		// Find the appointment.
		Appointment appointment = appointmentRepository.findById(appointmentId)
				.orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

		// Ensure the appointment belongs to the authenticated doctor.
		if (!appointment.getDoctor().getId().equals(doctor.getId())) {
			throw new ResourceNotFoundException("Appointment not found");
		}

		// Only accepted appointments can be completed.
		if (appointment.getStatus() != AppointmentStatus.ACCEPTED) {
		    throw new ConflictException("Only accepted appointments can be completed");
		}

		// Update appointment status.
		appointment.setStatus(AppointmentStatus.COMPLETED);

		Appointment savedAppointment = appointmentRepository.saveAndFlush(appointment);
		// Send appointment completion email to the patient.
		String patientEmail = savedAppointment.getPatient().getUser().getEmail();

		String emailSubject = "SlotSure - Appointment Completion Confirmation";

		String emailBody = String.format(
		        """
		        Hello %s,

		        Your appointment has been successfully completed!

		        Appointment Details:
		        Appointment ID: %d
		        Doctor: %s
		        Specialization: %s
		        Date: %s
		        Start Time: %s
		        End Time: %s
		        Consultation Fee: Rs. %s
		        Status: %s

		        Thank you for choosing SlotSure.

		        Regards,
		        SlotSure Team
		        """,
		        savedAppointment.getPatient().getUser().getFullName(),
		        savedAppointment.getId(),
		        doctor.getUser().getFullName(),
		        doctor.getSpecialization(),
		        savedAppointment.getAppointmentDate(),
		        savedAppointment.getStartTime(),
		        savedAppointment.getEndTime(),
		        savedAppointment.getConsultationFee(),
		        savedAppointment.getStatus()
		);

		try {
		    emailService.sendEmail(patientEmail, emailSubject, emailBody);
		} catch (MailException ex) {
		    logger.error(
		            "Appointment {} was completed, but completion email could not be sent to {}",
		            savedAppointment.getId(),
		            patientEmail,
		            ex
		    );
		}

		// Return updated appointment details.
		return new DoctorAppointmentResponse(savedAppointment.getId(), savedAppointment.getPatient().getId(),
				savedAppointment.getPatient().getUser().getFullName(),
				savedAppointment.getPatient().getUser().getEmail(), savedAppointment.getPatient().getPhoneNumber(),
				savedAppointment.getAppointmentDate(), savedAppointment.getStartTime(), savedAppointment.getEndTime(),
				savedAppointment.getStatus(), savedAppointment.getConsultationFee(), savedAppointment.getCreatedAt());
	}

}
