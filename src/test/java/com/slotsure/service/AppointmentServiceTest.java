
package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import org.springframework.mail.MailSendException;

import com.slotsure.dto.AppointmentBookingRequest;
import com.slotsure.dto.AppointmentResponse;
import com.slotsure.dto.DoctorAppointmentResponse;
import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Patient;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ConflictException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.AppointmentRepository;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

	private static final String PATIENT_EMAIL = "patient@slotsure.com";

	@Mock
	private AppointmentRepository appointmentRepository;

	@Mock
	private EmailService emailService;

	@Mock
	private PatientRepository patientRepository;

	@Mock
	private DoctorRepository doctorRepository;

	@Mock
	private DoctorAvailabilityRepository availabilityRepository;

	private AppointmentService appointmentService;

	private Patient patient;
	private Doctor doctor;
	private DoctorAvailability availability;

	@BeforeEach
	void setUp() {
		appointmentService = new AppointmentService(appointmentRepository, patientRepository, doctorRepository,
				availabilityRepository, emailService);

		patient = createPatient();
		doctor = createDoctor();
		availability = createAvailability();

		setPatientAuthentication();
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	// ==================== BOOK APPOINTMENT TESTS ====================

	@Test
	void bookAppointment_savesAppointmentAndReturnsResponse_whenRequestIsValid() {
		AppointmentBookingRequest request = createRequest(doctor.getId(), LocalDate.now().plusDays(1),
				LocalTime.of(9, 0));

		stubValidBooking(request);

		when(appointmentRepository.existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatusIn(doctor.getId(),
				request.getAppointmentDate(), request.getStartTime(),
				List.of(AppointmentStatus.BOOKED, AppointmentStatus.ACCEPTED))).thenReturn(false);

		when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(invocation -> {
			Appointment saved = invocation.getArgument(0);
			saved.setId(101L);
			saved.setCreatedAt(LocalDateTime.now());
			return saved;
		});

		AppointmentResponse response = appointmentService.bookAppointment(request);

		ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);

		verify(appointmentRepository).saveAndFlush(appointmentCaptor.capture());

		Appointment savedAppointment = appointmentCaptor.getValue();

		assertThat(savedAppointment.getPatient()).isSameAs(patient);
		assertThat(savedAppointment.getDoctor()).isSameAs(doctor);
		assertThat(savedAppointment.getAppointmentDate()).isEqualTo(request.getAppointmentDate());
		assertThat(savedAppointment.getStartTime()).isEqualTo(LocalTime.of(9, 0));
		assertThat(savedAppointment.getEndTime()).isEqualTo(LocalTime.of(9, 30));
		assertThat(savedAppointment.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
		assertThat(savedAppointment.getConsultationFee()).isEqualByComparingTo("750.00");

		assertThat(response.getAppointmentId()).isEqualTo(101L);
		assertThat(response.getDoctorId()).isEqualTo(1L);
		assertThat(response.getDoctorName()).isEqualTo("Dr. Asha Rao");
		assertThat(response.getSpecialization()).isEqualTo("Cardiology");
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
		assertThat(response.getConsultationFee()).isEqualByComparingTo("750.00");
		assertThat(response.getCreatedAt()).isNotNull();

		// Verify that booking confirmation email is sent to the patient's email.
		verify(emailService).sendEmail(eq(PATIENT_EMAIL), eq("SlotSure - Appointment Booking Confirmation"),
				any(String.class));
	}

	@Test
	void bookAppointment_throwsBadRequest_whenRequestIsNull() {
		assertThatThrownBy(() -> appointmentService.bookAppointment(null)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Booking request is required");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsBadRequest_whenDoctorIdIsInvalid() {
		AppointmentBookingRequest request = createRequest(0L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Valid doctor ID is required");
	}

	@Test
	void bookAppointment_throwsBadRequest_whenAppointmentDateIsMissing() {
		AppointmentBookingRequest request = createRequest(1L, null, LocalTime.of(9, 0));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Appointment date is required");
	}

	@Test
	void bookAppointment_throwsBadRequest_whenStartTimeIsMissing() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), null);

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Appointment start time is required");
	}

	@Test
	void bookAppointment_throwsAccessDenied_whenUserIsNotAuthenticated() {
		SecurityContextHolder.clearContext();

		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(AccessDeniedException.class);

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsAccessDenied_whenUserIsNotPatient() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
				"doctor@slotsure.com", "token", List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))));

		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(AccessDeniedException.class);

		verify(patientRepository, never()).findByUserEmail(any());
		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsResourceNotFound_whenPatientProfileDoesNotExist() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.bookAppointment(request))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Patient profile not found");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsResourceNotFound_whenDoctorIsNotAvailable() {
		AppointmentBookingRequest request = createRequest(999L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(doctorRepository.findApprovedAndActiveDoctorById(999L, DoctorStatus.APPROVED))
				.thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.bookAppointment(request))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Doctor not found");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsBadRequest_whenAppointmentDateIsInPast() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().minusDays(1), LocalTime.of(9, 0));

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(doctorRepository.findApprovedAndActiveDoctorById(1L, DoctorStatus.APPROVED))
				.thenReturn(Optional.of(doctor));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("past dates");

		verify(availabilityRepository, never()).findAndLockByDoctorIdAndAvailableDate(any(), any());

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsBadRequest_whenDoctorHasNoAvailability() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		stubPatientAndDoctor();

		when(availabilityRepository.findAndLockByDoctorIdAndAvailableDate(1L, request.getAppointmentDate()))
				.thenReturn(List.of());

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("not available");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsBadRequest_whenRequestedTimeIsNotAValidSlot() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 15));

		stubPatientAndDoctor();

		when(availabilityRepository.findAndLockByDoctorIdAndAvailableDate(1L, request.getAppointmentDate()))
				.thenReturn(List.of(availability));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("not a valid appointment slot");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsBadRequest_whenRequestedTimeHasAlreadyPassedToday() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now(), LocalTime.MIDNIGHT);

		stubPatientAndDoctor();

		availability.setStartTime(LocalTime.MIDNIGHT);
		availability.setEndTime(LocalTime.of(1, 0));

		when(availabilityRepository.findAndLockByDoctorIdAndAvailableDate(1L, request.getAppointmentDate()))
				.thenReturn(List.of(availability));

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("past time");

		verify(appointmentRepository, never()).save(any());
	}

	@Test
	void bookAppointment_throwsConflict_whenSlotIsAlreadyBooked() {
		AppointmentBookingRequest request = createRequest(1L, LocalDate.now().plusDays(1), LocalTime.of(9, 0));

		stubValidBooking(request);

		when(appointmentRepository.existsByDoctor_IdAndAppointmentDateAndStartTimeAndStatusIn(1L,
				request.getAppointmentDate(), request.getStartTime(),
				List.of(AppointmentStatus.BOOKED, AppointmentStatus.ACCEPTED))).thenReturn(true);

		assertThatThrownBy(() -> appointmentService.bookAppointment(request)).isInstanceOf(ConflictException.class)
				.hasMessageContaining("already been booked");

		verify(appointmentRepository, never()).save(any());
	}

	// ==================== PATIENT VIEW APPOINTMENTS TESTS ====================

	@Test
	void getMyAppointments_returnsAppointmentsBelongingToAuthenticatedPatient() {
		Appointment appointment = createAppointment();

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(10L))
				.thenReturn(List.of(appointment));

		List<AppointmentResponse> responses = appointmentService.getMyAppointments(null);

		assertThat(responses).hasSize(1);

		AppointmentResponse response = responses.get(0);

		assertThat(response.getAppointmentId()).isEqualTo(501L);
		assertThat(response.getDoctorId()).isEqualTo(1L);
		assertThat(response.getDoctorName()).isEqualTo("Dr. Asha Rao");
		assertThat(response.getSpecialization()).isEqualTo("Cardiology");
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.BOOKED);

		verify(appointmentRepository).findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(10L);
	}

	@Test
	void getMyAppointments_filtersAppointmentsByStatus_whenStatusIsProvided() {
		Appointment appointment = createAppointment();

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(10L,
				AppointmentStatus.BOOKED)).thenReturn(List.of(appointment));

		List<AppointmentResponse> responses = appointmentService.getMyAppointments(AppointmentStatus.BOOKED);

		assertThat(responses).hasSize(1);
		assertThat(responses.get(0).getStatus()).isEqualTo(AppointmentStatus.BOOKED);

		verify(appointmentRepository).findByPatient_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(10L,
				AppointmentStatus.BOOKED);

		verify(appointmentRepository, never()).findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(10L);
	}

	@Test
	void getMyAppointments_returnsEmptyList_whenPatientHasNoAppointments() {
		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(10L)).thenReturn(List.of());

		List<AppointmentResponse> responses = appointmentService.getMyAppointments(null);

		assertThat(responses).isEmpty();
	}

	@Test
	void getMyAppointments_throwsAccessDenied_whenUserIsNotAuthenticated() {
		SecurityContextHolder.clearContext();

		assertThatThrownBy(() -> appointmentService.getMyAppointments(null)).isInstanceOf(AccessDeniedException.class);

		verify(patientRepository, never()).findByUserEmail(any());

		verify(appointmentRepository, never()).findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(any());
	}

	@Test
	void getMyAppointments_throwsResourceNotFound_whenPatientProfileDoesNotExist() {
		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.getMyAppointments(null))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Patient profile not found");

		verify(appointmentRepository, never()).findByPatient_IdOrderByAppointmentDateDescStartTimeDesc(any());
	}

	// ==================== CANCEL APPOINTMENT TESTS ====================

	@Test
	void cancelAppointment_updatesStatusToCancelled_whenAppointmentBelongsToPatient() {
		Appointment appointment = createAppointment();

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		when(appointmentRepository.saveAndFlush(appointment)).thenReturn(appointment);

		AppointmentResponse response = appointmentService.cancelAppointment(501L);

		assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
		assertThat(response.getAppointmentId()).isEqualTo(501L);
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);

		verify(emailService).sendEmail(eq(PATIENT_EMAIL), eq("SlotSure - Appointment Cancellation Confirmation"),
				org.mockito.ArgumentMatchers.contains("Your appointment has been successfully cancelled."));
	}

	@Test
	void cancelAppointment_throwsResourceNotFound_whenAppointmentDoesNotExist() {
		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(999L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.cancelAppointment(999L))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Appointment not found");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void cancelAppointment_throwsResourceNotFound_whenAppointmentBelongsToAnotherPatient() {
		Appointment appointment = createAppointment();

		Patient anotherPatient = new Patient();
		anotherPatient.setId(20L);

		appointment.setPatient(anotherPatient);

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.cancelAppointment(501L))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Appointment not found");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void cancelAppointment_throwsConflict_whenAppointmentIsAlreadyCancelled() {
		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.CANCELLED);

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.cancelAppointment(501L)).isInstanceOf(ConflictException.class)
		.hasMessageContaining("Only booked or accepted appointments can be cancelled");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void cancelAppointment_throwsConflict_whenAppointmentIsAlreadyCompleted() {
		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.COMPLETED);

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.cancelAppointment(501L)).isInstanceOf(ConflictException.class)
		.hasMessageContaining("Only booked or accepted appointments can be cancelled");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void cancelAppointment_throwsBadRequest_whenAppointmentIdIsInvalid() {
		assertThatThrownBy(() -> appointmentService.cancelAppointment(0L)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Valid appointment ID is required");

		verify(patientRepository, never()).findByUserEmail(any());
		verify(appointmentRepository, never()).findById(any());
	}

	@Test
	void cancelAppointment_throwsAccessDenied_whenUserIsNotAuthenticated() {
		SecurityContextHolder.clearContext();

		assertThatThrownBy(() -> appointmentService.cancelAppointment(501L)).isInstanceOf(AccessDeniedException.class);

		verify(patientRepository, never()).findByUserEmail(any());
		verify(appointmentRepository, never()).findById(any());
	}

	@Test
	void cancelAppointment_stillCancelsAppointment_whenEmailSendingFails() {
		Appointment appointment = createAppointment();

		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		when(appointmentRepository.saveAndFlush(appointment)).thenReturn(appointment);

		doThrow(new MailSendException("SMTP server unavailable")).when(emailService).sendEmail(eq(PATIENT_EMAIL),
				eq("SlotSure - Appointment Cancellation Confirmation"), any(String.class));

		AppointmentResponse response = appointmentService.cancelAppointment(501L);

		assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);

		verify(appointmentRepository).saveAndFlush(appointment);
		verify(emailService).sendEmail(eq(PATIENT_EMAIL), eq("SlotSure - Appointment Cancellation Confirmation"),
				any(String.class));
	}
	// ==================== DOCTOR APPOINTMENT TESTS ====================

	@Test
	void getDoctorAppointments_returnsAppointmentsBelongingToAuthenticatedDoctor() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(1L))
				.thenReturn(List.of(appointment));

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(null, null);

		assertThat(responses).hasSize(1);

		DoctorAppointmentResponse response = responses.get(0);

		assertThat(response.getAppointmentId()).isEqualTo(501L);
		assertThat(response.getPatientId()).isEqualTo(10L);
		assertThat(response.getPatientName()).isEqualTo("Test Patient");
		assertThat(response.getPatientEmail()).isEqualTo(PATIENT_EMAIL);
		assertThat(response.getAppointmentDate()).isEqualTo(appointment.getAppointmentDate());
		assertThat(response.getStartTime()).isEqualTo(LocalTime.of(9, 0));
		assertThat(response.getEndTime()).isEqualTo(LocalTime.of(9, 30));
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
		assertThat(response.getConsultationFee()).isEqualByComparingTo("750.00");

		verify(appointmentRepository).findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(1L);
	}

	@Test
	void getDoctorAppointments_returnsEmptyList_whenDoctorHasNoAppointments() {
		setDoctorAuthentication();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(1L)).thenReturn(List.of());

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(null, null);

		assertThat(responses).isEmpty();
	}

	@Test
	void getDoctorAppointments_throwsAccessDenied_whenUserIsNotDoctor() {
		assertThatThrownBy(() -> appointmentService.getDoctorAppointments(null, null))
				.isInstanceOf(AccessDeniedException.class);

		verify(doctorRepository, never()).findWithUserByUserEmail(any());

		verify(appointmentRepository, never()).findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(any());
	}

	@Test
	void getDoctorAppointments_throwsResourceNotFound_whenDoctorProfileDoesNotExist() {
		setDoctorAuthentication();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.getDoctorAppointments(null, null))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Doctor profile not found");

		verify(appointmentRepository, never()).findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(any());
	}

	@Test
	void getDoctorAppointments_filtersAppointmentsByDate_whenDateIsProvided() {
		setDoctorAuthentication();

		LocalDate appointmentDate = LocalDate.now().plusDays(1);
		Appointment appointment = createAppointment();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(1L, appointmentDate))
				.thenReturn(List.of(appointment));

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(appointmentDate, null);

		assertThat(responses).hasSize(1);
		assertThat(responses.get(0).getAppointmentId()).isEqualTo(501L);
		assertThat(responses.get(0).getAppointmentDate()).isEqualTo(appointmentDate);

		verify(appointmentRepository).findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(1L, appointmentDate);

		verify(appointmentRepository, never()).findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(1L);
	}

	@Test
	void getDoctorAppointments_returnsEmptyList_whenNoAppointmentsExistOnSelectedDate() {
		setDoctorAuthentication();

		LocalDate appointmentDate = LocalDate.now().plusDays(2);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(1L, appointmentDate))
				.thenReturn(List.of());

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(appointmentDate, null);

		assertThat(responses).isEmpty();

		verify(appointmentRepository).findByDoctor_IdAndAppointmentDateOrderByStartTimeAsc(1L, appointmentDate);
	}

	@Test
	void getDoctorAppointments_filtersAppointmentsByStatus_whenStatusIsProvided() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(1L,
				AppointmentStatus.BOOKED)).thenReturn(List.of(appointment));

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(null,
				AppointmentStatus.BOOKED);

		assertThat(responses).hasSize(1);
		assertThat(responses.get(0).getStatus()).isEqualTo(AppointmentStatus.BOOKED);

		verify(appointmentRepository).findByDoctor_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(1L,
				AppointmentStatus.BOOKED);

		verify(appointmentRepository, never()).findByDoctor_IdOrderByAppointmentDateDescStartTimeDesc(1L);
	}

	@Test
	void getDoctorAppointments_filtersAppointmentsByDateAndStatus() {
		setDoctorAuthentication();

		LocalDate appointmentDate = LocalDate.now().plusDays(1);
		Appointment appointment = createAppointment();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdAndAppointmentDateAndStatusOrderByStartTimeAsc(1L, appointmentDate,
				AppointmentStatus.BOOKED)).thenReturn(List.of(appointment));

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(appointmentDate,
				AppointmentStatus.BOOKED);

		assertThat(responses).hasSize(1);
		assertThat(responses.get(0).getAppointmentDate()).isEqualTo(appointmentDate);
		assertThat(responses.get(0).getStatus()).isEqualTo(AppointmentStatus.BOOKED);

		verify(appointmentRepository).findByDoctor_IdAndAppointmentDateAndStatusOrderByStartTimeAsc(1L, appointmentDate,
				AppointmentStatus.BOOKED);
	}

	@Test
	void getDoctorAppointments_returnsEmptyList_whenNoAppointmentsMatchStatus() {
		setDoctorAuthentication();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findByDoctor_IdAndStatusOrderByAppointmentDateDescStartTimeDesc(1L,
				AppointmentStatus.COMPLETED)).thenReturn(List.of());

		List<DoctorAppointmentResponse> responses = appointmentService.getDoctorAppointments(null,
				AppointmentStatus.COMPLETED);

		assertThat(responses).isEmpty();
	}
	@Test
	void cancelAppointment_updatesStatusToCancelled_whenAppointmentIsAccepted() {
	    Appointment appointment = createAppointment();
	    appointment.setStatus(AppointmentStatus.ACCEPTED);

	    when(patientRepository.findByUserEmail(PATIENT_EMAIL))
	            .thenReturn(Optional.of(patient));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    when(appointmentRepository.saveAndFlush(appointment))
	            .thenReturn(appointment);

	    AppointmentResponse response = appointmentService.cancelAppointment(501L);

	    assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
	    assertThat(response.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);

	    verify(emailService).sendEmail(
	            eq(PATIENT_EMAIL),
	            eq("SlotSure - Appointment Cancellation Confirmation"),
	            any(String.class)
	    );
	}
	@Test
	void acceptAppointment_updatesStatusToAccepted_whenAppointmentBelongsToDoctor() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    when(appointmentRepository.saveAndFlush(appointment))
	            .thenReturn(appointment);

	    DoctorAppointmentResponse response =
	            appointmentService.acceptAppointment(501L);

	    assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.ACCEPTED);
	    assertThat(response.getAppointmentId()).isEqualTo(501L);
	    assertThat(response.getStatus()).isEqualTo(AppointmentStatus.ACCEPTED);

	    verify(appointmentRepository).saveAndFlush(appointment);
	    verify(emailService).sendEmail(
	            eq(PATIENT_EMAIL),
	            eq("SlotSure - Appointment Acceptance Confirmation"),
	            any(String.class)
	    );
	}
	@Test
	void acceptAppointment_stillAcceptsAppointment_whenEmailSendingFails() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    when(appointmentRepository.saveAndFlush(appointment))
	            .thenReturn(appointment);

	    doThrow(new MailSendException("SMTP server unavailable"))
	            .when(emailService)
	            .sendEmail(
	                    eq(PATIENT_EMAIL),
	                    eq("SlotSure - Appointment Acceptance Confirmation"),
	                    any(String.class)
	            );

	    DoctorAppointmentResponse response =
	            appointmentService.acceptAppointment(501L);

	    assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.ACCEPTED);
	    assertThat(response.getStatus()).isEqualTo(AppointmentStatus.ACCEPTED);

	    verify(appointmentRepository).saveAndFlush(appointment);

	    verify(emailService).sendEmail(
	            eq(PATIENT_EMAIL),
	            eq("SlotSure - Appointment Acceptance Confirmation"),
	            any(String.class)
	    );
	}
	@Test
	void rejectAppointment_updatesStatusToRejectedAndSendsEmail_whenAppointmentBelongsToDoctor() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    when(appointmentRepository.saveAndFlush(appointment))
	            .thenReturn(appointment);

	    DoctorAppointmentResponse response =
	            appointmentService.rejectAppointment(501L);

	    assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.REJECTED);
	    assertThat(response.getAppointmentId()).isEqualTo(501L);
	    assertThat(response.getStatus()).isEqualTo(AppointmentStatus.REJECTED);

	    verify(appointmentRepository).saveAndFlush(appointment);

	    verify(emailService).sendEmail(
	            eq(PATIENT_EMAIL),
	            eq("SlotSure - Appointment Rejection Notification"),
	            any(String.class)
	    );
	}
	@Test
	void rejectAppointment_stillRejectsAppointment_whenEmailSendingFails() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    when(appointmentRepository.saveAndFlush(appointment))
	            .thenReturn(appointment);

	    doThrow(new MailSendException("SMTP server unavailable"))
	            .when(emailService)
	            .sendEmail(
	                    eq(PATIENT_EMAIL),
	                    eq("SlotSure - Appointment Rejection Notification"),
	                    any(String.class)
	            );

	    DoctorAppointmentResponse response =
	            appointmentService.rejectAppointment(501L);

	    assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.REJECTED);
	    assertThat(response.getStatus()).isEqualTo(AppointmentStatus.REJECTED);

	    verify(appointmentRepository).saveAndFlush(appointment);

	    verify(emailService).sendEmail(
	            eq(PATIENT_EMAIL),
	            eq("SlotSure - Appointment Rejection Notification"),
	            any(String.class)
	    );
	}
	@Test
	void rejectAppointment_throwsConflict_whenAppointmentIsAlreadyAccepted() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();
	    appointment.setStatus(AppointmentStatus.ACCEPTED);

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    assertThatThrownBy(() -> appointmentService.rejectAppointment(501L))
	            .isInstanceOf(ConflictException.class)
	            .hasMessageContaining("Only booked appointments can be rejected");

	    verify(appointmentRepository, never()).saveAndFlush(any());
	}
	@Test
	void acceptAppointment_throwsConflict_whenAppointmentIsAlreadyAccepted() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();
	    appointment.setStatus(AppointmentStatus.ACCEPTED);

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    assertThatThrownBy(() -> appointmentService.acceptAppointment(501L))
	            .isInstanceOf(ConflictException.class)
	            .hasMessageContaining("Only booked appointments can be accepted");

	    verify(appointmentRepository, never()).saveAndFlush(any());
	}
	@Test
	void rejectAppointment_throwsResourceNotFound_whenAppointmentBelongsToAnotherDoctor() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    Doctor anotherDoctor = new Doctor();
	    anotherDoctor.setId(2L);
	    appointment.setDoctor(anotherDoctor);

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    assertThatThrownBy(() -> appointmentService.rejectAppointment(501L))
	            .isInstanceOf(ResourceNotFoundException.class)
	            .hasMessageContaining("Appointment not found");

	    verify(appointmentRepository, never()).saveAndFlush(any());
	    verify(emailService, never()).sendEmail(any(), any(), any());
	}
	@Test
	void acceptAppointment_throwsResourceNotFound_whenAppointmentBelongsToAnotherDoctor() {
	    setDoctorAuthentication();

	    Appointment appointment = createAppointment();

	    Doctor anotherDoctor = new Doctor();
	    anotherDoctor.setId(2L);
	    appointment.setDoctor(anotherDoctor);

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(501L))
	            .thenReturn(Optional.of(appointment));

	    assertThatThrownBy(() -> appointmentService.acceptAppointment(501L))
	            .isInstanceOf(ResourceNotFoundException.class)
	            .hasMessageContaining("Appointment not found");

	    verify(appointmentRepository, never()).saveAndFlush(any());
	    verify(emailService, never()).sendEmail(any(), any(), any());
	}
	@Test
	void acceptAppointment_throwsBadRequest_whenAppointmentIdIsInvalid() {
	    setDoctorAuthentication();

	    assertThatThrownBy(() -> appointmentService.acceptAppointment(0L))
	            .isInstanceOf(BadRequestException.class)
	            .hasMessageContaining("Valid appointment ID is required");

	    verify(doctorRepository, never()).findWithUserByUserEmail(any());
	    verify(appointmentRepository, never()).findById(any());
	}
	@Test
	void rejectAppointment_throwsBadRequest_whenAppointmentIdIsInvalid() {
	    setDoctorAuthentication();

	    assertThatThrownBy(() -> appointmentService.rejectAppointment(0L))
	            .isInstanceOf(BadRequestException.class)
	            .hasMessageContaining("Valid appointment ID is required");

	    verify(doctorRepository, never()).findWithUserByUserEmail(any());
	    verify(appointmentRepository, never()).findById(any());
	}
	@Test
	void rejectAppointment_throwsResourceNotFound_whenAppointmentDoesNotExist() {
	    setDoctorAuthentication();

	    when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com"))
	            .thenReturn(Optional.of(doctor));

	    when(appointmentRepository.findById(999L))
	            .thenReturn(Optional.empty());

	    assertThatThrownBy(() -> appointmentService.rejectAppointment(999L))
	            .isInstanceOf(ResourceNotFoundException.class)
	            .hasMessageContaining("Appointment not found");

	    verify(appointmentRepository, never()).saveAndFlush(any());
	}

	// ==================== COMPLETE APPOINTMENT TESTS ====================

	@Test
	void completeAppointment_updatesStatusToCompleted_whenAppointmentBelongsToDoctor() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.ACCEPTED);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		when(appointmentRepository.saveAndFlush(appointment)).thenReturn(appointment);

		DoctorAppointmentResponse response = appointmentService.completeAppointment(501L);

		assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
		assertThat(response.getAppointmentId()).isEqualTo(501L);
		assertThat(response.getPatientId()).isEqualTo(10L);
		assertThat(response.getPatientName()).isEqualTo("Test Patient");
		assertThat(response.getPatientEmail()).isEqualTo(PATIENT_EMAIL);
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);

		verify(appointmentRepository).saveAndFlush(appointment);
		verify(emailService).sendEmail(eq(PATIENT_EMAIL), eq("SlotSure - Appointment Completion Confirmation"),
				org.mockito.ArgumentMatchers.contains("Your appointment has been successfully completed!"));
	}

	@Test
	void completeAppointment_stillCompletesAppointment_whenEmailSendingFails() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.ACCEPTED);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		when(appointmentRepository.saveAndFlush(appointment)).thenReturn(appointment);

		doThrow(new MailSendException("SMTP server unavailable")).when(emailService).sendEmail(eq(PATIENT_EMAIL),
				eq("SlotSure - Appointment Completion Confirmation"), any(String.class));

		DoctorAppointmentResponse response = appointmentService.completeAppointment(501L);

		assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
		assertThat(response.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);

		verify(appointmentRepository).saveAndFlush(appointment);

		verify(emailService).sendEmail(eq(PATIENT_EMAIL), eq("SlotSure - Appointment Completion Confirmation"),
				any(String.class));
	}

	@Test
	void completeAppointment_throwsBadRequest_whenAppointmentIdIsInvalid() {
		assertThatThrownBy(() -> appointmentService.completeAppointment(0L)).isInstanceOf(BadRequestException.class)
				.hasMessageContaining("Valid appointment ID is required");

		verify(doctorRepository, never()).findWithUserByUserEmail(any());
		verify(appointmentRepository, never()).findById(any());
		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void completeAppointment_throwsAccessDenied_whenUserIsNotAuthenticated() {
		SecurityContextHolder.clearContext();

		assertThatThrownBy(() -> appointmentService.completeAppointment(501L))
				.isInstanceOf(AccessDeniedException.class);

		verify(doctorRepository, never()).findWithUserByUserEmail(any());
		verify(appointmentRepository, never()).findById(any());
	}

	@Test
	void completeAppointment_throwsAccessDenied_whenUserIsNotDoctor() {
		assertThatThrownBy(() -> appointmentService.completeAppointment(501L))
				.isInstanceOf(AccessDeniedException.class);

		verify(doctorRepository, never()).findWithUserByUserEmail(any());
		verify(appointmentRepository, never()).findById(any());
	}

	@Test
	void completeAppointment_throwsResourceNotFound_whenDoctorProfileDoesNotExist() {
		setDoctorAuthentication();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.completeAppointment(501L))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Doctor profile not found");

		verify(appointmentRepository, never()).findById(any());
	}

	@Test
	void completeAppointment_throwsResourceNotFound_whenAppointmentDoesNotExist() {
		setDoctorAuthentication();

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(999L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> appointmentService.completeAppointment(999L))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Appointment not found");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void completeAppointment_throwsResourceNotFound_whenAppointmentBelongsToAnotherDoctor() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();

		Doctor anotherDoctor = new Doctor();
		anotherDoctor.setId(2L);

		appointment.setDoctor(anotherDoctor);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.completeAppointment(501L))
				.isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Appointment not found");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void completeAppointment_throwsConflict_whenAppointmentIsAlreadyCancelled() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.CANCELLED);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.completeAppointment(501L)).isInstanceOf(ConflictException.class)
		.hasMessageContaining("Only accepted appointments can be completed");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	@Test
	void completeAppointment_throwsConflict_whenAppointmentIsAlreadyCompleted() {
		setDoctorAuthentication();

		Appointment appointment = createAppointment();
		appointment.setStatus(AppointmentStatus.COMPLETED);

		when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

		when(appointmentRepository.findById(501L)).thenReturn(Optional.of(appointment));

		assertThatThrownBy(() -> appointmentService.completeAppointment(501L)).isInstanceOf(ConflictException.class)
		.hasMessageContaining("Only accepted appointments can be completed");

		verify(appointmentRepository, never()).saveAndFlush(any());
	}

	// ==================== HELPER METHODS ====================

	private Appointment createAppointment() {
		Appointment result = new Appointment();
		result.setId(501L);
		result.setPatient(patient);
		result.setDoctor(doctor);
		result.setAppointmentDate(LocalDate.now().plusDays(1));
		result.setStartTime(LocalTime.of(9, 0));
		result.setEndTime(LocalTime.of(9, 30));
		result.setStatus(AppointmentStatus.BOOKED);
		result.setConsultationFee(new BigDecimal("750.00"));
		result.setCreatedAt(LocalDateTime.now());

		return result;
	}

	private void stubValidBooking(AppointmentBookingRequest request) {
		stubPatientAndDoctor();

		when(availabilityRepository.findAndLockByDoctorIdAndAvailableDate(doctor.getId(), request.getAppointmentDate()))
				.thenReturn(List.of(availability));
	}

	private void stubPatientAndDoctor() {
		when(patientRepository.findByUserEmail(PATIENT_EMAIL)).thenReturn(Optional.of(patient));

		when(doctorRepository.findApprovedAndActiveDoctorById(doctor.getId(), DoctorStatus.APPROVED))
				.thenReturn(Optional.of(doctor));
	}

	private void setPatientAuthentication() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(PATIENT_EMAIL,
				"token", List.of(new SimpleGrantedAuthority("ROLE_PATIENT"))));
	}

	private void setDoctorAuthentication() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
				"doctor@slotsure.com", "token", List.of(new SimpleGrantedAuthority("ROLE_DOCTOR"))));
	}

	private AppointmentBookingRequest createRequest(Long doctorId, LocalDate date, LocalTime startTime) {
		AppointmentBookingRequest request = new AppointmentBookingRequest();
		request.setDoctorId(doctorId);
		request.setAppointmentDate(date);
		request.setStartTime(startTime);

		return request;
	}

	private Patient createPatient() {
		User user = new User();
		user.setId(101L);
		user.setFullName("Test Patient");
		user.setEmail(PATIENT_EMAIL);
		user.setRole(Role.PATIENT);
		user.setEnabled(true);

		Patient result = new Patient();
		result.setId(10L);
		result.setUser(user);

		return result;
	}

	private Doctor createDoctor() {
		User user = new User();
		user.setId(201L);
		user.setFullName("Dr. Asha Rao");
		user.setEmail("doctor@slotsure.com");
		user.setRole(Role.DOCTOR);
		user.setEnabled(true);

		Doctor result = new Doctor();
		result.setId(1L);
		result.setUser(user);
		result.setSpecialization("Cardiology");
		result.setQualification("MBBS, MD");
		result.setExperience(8);
		result.setConsultationFee(new BigDecimal("750.00"));
		result.setStatus(DoctorStatus.APPROVED);
		result.setActive(true);

		return result;
	}

	private DoctorAvailability createAvailability() {
		DoctorAvailability result = new DoctorAvailability();
		result.setId(1L);
		result.setDoctor(doctor);
		result.setAvailableDate(LocalDate.now().plusDays(1));
		result.setStartTime(LocalTime.of(9, 0));
		result.setEndTime(LocalTime.of(12, 0));
		result.setSlotDurationMinutes(30);

		return result;
	}
}
