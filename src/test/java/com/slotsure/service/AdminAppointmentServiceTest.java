
package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.slotsure.dto.AdminAppointmentResponse;
import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.Patient;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.AppointmentRepository;

@ExtendWith(MockitoExtension.class)
class AdminAppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    private AdminAppointmentService adminAppointmentService;

    @BeforeEach
    void setUp() {
        adminAppointmentService =
                new AdminAppointmentService(appointmentRepository);
    }

    private Appointment createAppointment() {

        Appointment appointment = mock(Appointment.class);
        Patient patient = mock(Patient.class);
        Doctor doctor = mock(Doctor.class);
        User patientUser = mock(User.class);
        User doctorUser = mock(User.class);

        when(appointment.getId()).thenReturn(1L);

        when(appointment.getPatient()).thenReturn(patient);
        when(patient.getId()).thenReturn(10L);
        when(patient.getUser()).thenReturn(patientUser);
        when(patientUser.getFullName()).thenReturn("Test Patient");
        when(patientUser.getEmail()).thenReturn("patient@test.com");
        when(patient.getPhoneNumber()).thenReturn("9876543210");

        when(appointment.getDoctor()).thenReturn(doctor);
        when(doctor.getId()).thenReturn(20L);
        when(doctor.getUser()).thenReturn(doctorUser);
        when(doctorUser.getFullName()).thenReturn("Dr. Test");
        when(doctor.getSpecialization()).thenReturn("Cardiology");

        when(appointment.getAppointmentDate())
                .thenReturn(LocalDate.of(2026, 12, 30));
        when(appointment.getStartTime())
                .thenReturn(LocalTime.of(9, 0));
        when(appointment.getEndTime())
                .thenReturn(LocalTime.of(9, 30));
        when(appointment.getStatus())
                .thenReturn(AppointmentStatus.BOOKED);
        when(appointment.getConsultationFee())
                .thenReturn(new BigDecimal("500.00"));
        when(appointment.getCreatedAt())
                .thenReturn(LocalDateTime.of(2026, 12, 29, 10, 0));

        return appointment;
    }

    @Test
    void getAllAppointments_returnsAllAppointments() {

        Appointment appointment = createAppointment();

        when(appointmentRepository
                .findAllByOrderByAppointmentDateDescStartTimeDesc())
                .thenReturn(List.of(appointment));

        List<AdminAppointmentResponse> response =
                adminAppointmentService.getAllAppointments(null, null);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getAppointmentId()).isEqualTo(1L);
        assertThat(response.get(0).getPatientName()).isEqualTo("Test Patient");
        assertThat(response.get(0).getDoctorName()).isEqualTo("Dr. Test");
        assertThat(response.get(0).getStatus())
                .isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void getAllAppointments_filtersByDate() {

        LocalDate date = LocalDate.of(2026, 12, 30);
        Appointment appointment = createAppointment();

        when(appointmentRepository
                .findByAppointmentDateOrderByStartTimeAsc(date))
                .thenReturn(List.of(appointment));

        List<AdminAppointmentResponse> response =
                adminAppointmentService.getAllAppointments(date, null);

        assertThat(response).hasSize(1);

        verify(appointmentRepository)
                .findByAppointmentDateOrderByStartTimeAsc(date);
    }

    @Test
    void getAllAppointments_filtersByStatus() {

        Appointment appointment = createAppointment();

        when(appointmentRepository
                .findByStatusOrderByAppointmentDateDescStartTimeDesc(
                        AppointmentStatus.BOOKED))
                .thenReturn(List.of(appointment));

        List<AdminAppointmentResponse> response =
                adminAppointmentService.getAllAppointments(
                        null, AppointmentStatus.BOOKED);

        assertThat(response).hasSize(1);

        verify(appointmentRepository)
                .findByStatusOrderByAppointmentDateDescStartTimeDesc(
                        AppointmentStatus.BOOKED);
    }

    @Test
    void getAllAppointments_filtersByDateAndStatus() {

        LocalDate date = LocalDate.of(2026, 12, 30);
        Appointment appointment = createAppointment();

        when(appointmentRepository
                .findByAppointmentDateAndStatusOrderByStartTimeAsc(
                        date, AppointmentStatus.BOOKED))
                .thenReturn(List.of(appointment));

        List<AdminAppointmentResponse> response =
                adminAppointmentService.getAllAppointments(
                        date, AppointmentStatus.BOOKED);

        assertThat(response).hasSize(1);

        verify(appointmentRepository)
                .findByAppointmentDateAndStatusOrderByStartTimeAsc(
                        date, AppointmentStatus.BOOKED);
    }

    @Test
    void getAppointmentById_returnsAppointment() {

        Appointment appointment = createAppointment();

        when(appointmentRepository.findById(1L))
                .thenReturn(Optional.of(appointment));

        AdminAppointmentResponse response =
                adminAppointmentService.getAppointmentById(1L);

        assertThat(response.getAppointmentId()).isEqualTo(1L);
        assertThat(response.getPatientEmail()).isEqualTo("patient@test.com");
        assertThat(response.getSpecialization()).isEqualTo("Cardiology");
        assertThat(response.getConsultationFee())
                .isEqualByComparingTo("500.00");
    }

    @Test
    void getAppointmentById_throwsExceptionWhenNotFound() {

        when(appointmentRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                adminAppointmentService.getAppointmentById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment not found");
    }

    @Test
    void getAppointmentById_throwsExceptionForInvalidId() {

        assertThatThrownBy(() ->
                adminAppointmentService.getAppointmentById(0L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Valid appointment ID is required");
    }
}
