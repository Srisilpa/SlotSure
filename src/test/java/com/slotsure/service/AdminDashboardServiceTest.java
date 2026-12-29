package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.repository.AppointmentRepository;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    private AdminDashboardService adminDashboardService;

    @BeforeEach
    void setUp() {
        adminDashboardService = new AdminDashboardService(
                patientRepository,
                doctorRepository,
                appointmentRepository);
    }

    @Test
    void getDashboardStatistics_returnsAllCounts() {

        when(patientRepository.count()).thenReturn(20L);

        when(doctorRepository.count()).thenReturn(10L);
        when(doctorRepository.countByStatus(DoctorStatus.PENDING)).thenReturn(2L);
        when(doctorRepository.countByStatus(DoctorStatus.APPROVED)).thenReturn(6L);
        when(doctorRepository.countByStatus(DoctorStatus.REJECTED)).thenReturn(2L);

        when(appointmentRepository.count()).thenReturn(30L);
        when(appointmentRepository.countByStatus(AppointmentStatus.BOOKED)).thenReturn(5L);
        when(appointmentRepository.countByStatus(AppointmentStatus.ACCEPTED)).thenReturn(10L);
        when(appointmentRepository.countByStatus(AppointmentStatus.REJECTED)).thenReturn(3L);
        when(appointmentRepository.countByStatus(AppointmentStatus.CANCELLED)).thenReturn(7L);
        when(appointmentRepository.countByStatus(AppointmentStatus.COMPLETED)).thenReturn(5L);

        var response = adminDashboardService.getDashboardStatistics();

        assertThat(response.getTotalPatients()).isEqualTo(20L);
        assertThat(response.getTotalDoctors()).isEqualTo(10L);
        assertThat(response.getPendingDoctors()).isEqualTo(2L);
        assertThat(response.getApprovedDoctors()).isEqualTo(6L);
        assertThat(response.getRejectedDoctors()).isEqualTo(2L);

        assertThat(response.getTotalAppointments()).isEqualTo(30L);
        assertThat(response.getBookedAppointments()).isEqualTo(5L);
        assertThat(response.getAcceptedAppointments()).isEqualTo(10L);
        assertThat(response.getRejectedAppointments()).isEqualTo(3L);
        assertThat(response.getCancelledAppointments()).isEqualTo(7L);
        assertThat(response.getCompletedAppointments()).isEqualTo(5L);
    }
}