
package com.slotsure.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.slotsure.dto.AdminAppointmentResponse;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.AdminAppointmentService;
import com.slotsure.repository.DoctorRepository;

@WebMvcTest(AdminAppointmentController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class, DoctorAuthorizationManager.class })
@TestPropertySource(properties = { "jwt.secret=slotsure-admin-controller-test-secret-key-32-bytes",
		"jwt.expiration-ms=3600000" })
class AdminAppointmentControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private AdminAppointmentService adminAppointmentService;
	@MockitoBean
	private DoctorRepository doctorRepository;

	@Test
	void adminAppointmentEndpointsWithoutToken_returnUnauthorized() throws Exception {

		mockMvc.perform(get("/api/admin/appointments")).andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/admin/appointments/1")).andExpect(status().isUnauthorized());
	}

	@Test
	void adminAppointmentEndpointsWithNonAdminToken_returnForbidden() throws Exception {

		String patientToken = createToken(1L, "patient@slotsure.com", Role.PATIENT);

		String doctorToken = createToken(2L, "doctor@slotsure.com", Role.DOCTOR);

		mockMvc.perform(get("/api/admin/appointments").header("Authorization", "Bearer " + patientToken))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/appointments/1").header("Authorization", "Bearer " + doctorToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void getAllAppointmentsWithAdminToken_returnsAppointments() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		AdminAppointmentResponse appointment = createAppointmentResponse();

		when(adminAppointmentService.getAllAppointments(null, null)).thenReturn(List.of(appointment));

		mockMvc.perform(get("/api/admin/appointments").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].appointmentId").value(1))
				.andExpect(jsonPath("$[0].patientName").value("Test Patient"))
				.andExpect(jsonPath("$[0].doctorName").value("Dr. Test"))
				.andExpect(jsonPath("$[0].status").value("BOOKED"))
				.andExpect(jsonPath("$[0].specialization").value("Cardiology"));
	}

	@Test
	void getAppointmentsWithDateFilter_returnsAppointments() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		LocalDate date = LocalDate.of(2026, 12, 30);

		when(adminAppointmentService.getAllAppointments(date, null)).thenReturn(List.of(createAppointmentResponse()));

		mockMvc.perform(get("/api/admin/appointments").param("date", "2026-12-30").header("Authorization",
				"Bearer " + adminToken)).andExpect(status().isOk()).andExpect(jsonPath("$[0].appointmentId").value(1));

		verify(adminAppointmentService).getAllAppointments(date, null);
	}

	@Test
	void getAppointmentsWithStatusFilter_returnsAppointments() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		when(adminAppointmentService.getAllAppointments(null, AppointmentStatus.BOOKED))
				.thenReturn(List.of(createAppointmentResponse()));

		mockMvc.perform(get("/api/admin/appointments").param("status", "BOOKED").header("Authorization",
				"Bearer " + adminToken)).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("BOOKED"));

		verify(adminAppointmentService).getAllAppointments(null, AppointmentStatus.BOOKED);
	}

	@Test
	void getAppointmentsWithDateAndStatusFilters_returnsAppointments() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		LocalDate date = LocalDate.of(2026, 12, 30);

		when(adminAppointmentService.getAllAppointments(date, AppointmentStatus.BOOKED))
				.thenReturn(List.of(createAppointmentResponse()));

		mockMvc.perform(get("/api/admin/appointments").param("date", "2026-12-30").param("status", "BOOKED")
				.header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].appointmentId").value(1)).andExpect(jsonPath("$[0].status").value("BOOKED"));

		verify(adminAppointmentService).getAllAppointments(date, AppointmentStatus.BOOKED);
	}

	@Test
	void getAppointmentByIdWithAdminToken_returnsDetails() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		when(adminAppointmentService.getAppointmentById(1L)).thenReturn(createAppointmentResponse());

		mockMvc.perform(get("/api/admin/appointments/1").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.appointmentId").value(1))
				.andExpect(jsonPath("$.patientEmail").value("patient@test.com"))
				.andExpect(jsonPath("$.doctorName").value("Dr. Test"))
				.andExpect(jsonPath("$.consultationFee").value(500.00));
	}

	@Test
	void getAppointmentById_whenNotFound_returns404() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		when(adminAppointmentService.getAppointmentById(999L))
				.thenThrow(new ResourceNotFoundException("Appointment not found with id: 999"));

		mockMvc.perform(get("/api/admin/appointments/999").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Appointment not found with id: 999"));
	}

	@Test
	void getAppointmentsWithInvalidDate_returnsBadRequest() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		mockMvc.perform(get("/api/admin/appointments").param("date", "30-12-2026").header("Authorization",
				"Bearer " + adminToken)).andExpect(status().isBadRequest());
	}

	@Test
	void getAppointmentsWithInvalidStatus_returnsBadRequest() throws Exception {

		String adminToken = createToken(99L, "admin@slotsure.com", Role.ADMIN);

		mockMvc.perform(get("/api/admin/appointments").param("status", "INVALID").header("Authorization",
				"Bearer " + adminToken)).andExpect(status().isBadRequest());
	}

	private AdminAppointmentResponse createAppointmentResponse() {

		return new AdminAppointmentResponse(1L, 10L, "Test Patient", "patient@test.com", "9876543210", 20L, "Dr. Test",
				"Cardiology", LocalDate.of(2026, 12, 30), LocalTime.of(9, 0), LocalTime.of(9, 30),
				AppointmentStatus.BOOKED, new BigDecimal("500.00"), LocalDateTime.of(2026, 12, 29, 10, 0));
	}

	private String createToken(Long id, String email, Role role) {

		User user = new User();
		user.setId(id);
		user.setEmail(email);
		user.setRole(role);

		return jwtService.generateToken(user);
	}
}
