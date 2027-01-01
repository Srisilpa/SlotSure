
package com.slotsure.service;

import com.slotsure.dto.AvailableTimeSlotResponse;
import com.slotsure.entity.Appointment;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.AppointmentRepository;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicDoctorAvailabilityServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorAvailabilityRepository availabilityRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private PublicDoctorAvailabilityService availabilityService;

    private Doctor doctor;
    private User user;

    private void mockApprovedDoctor(Long doctorId) {

        doctor = mock(Doctor.class);
        user = mock(User.class);

        when(doctor.getStatus()).thenReturn(DoctorStatus.APPROVED);
        when(doctor.isActive()).thenReturn(true);
        when(doctor.getUser()).thenReturn(user);
        when(user.isEnabled()).thenReturn(true);

        when(doctorRepository.findApprovedAndActiveDoctorById(
                doctorId, DoctorStatus.APPROVED))
                .thenReturn(Optional.of(doctor));
    }

    private DoctorAvailability mockAvailability(
            String startTime, String endTime, int duration) {

        DoctorAvailability availability = mock(DoctorAvailability.class);

        when(availability.getStartTime())
                .thenReturn(LocalTime.parse(startTime));

        when(availability.getEndTime())
                .thenReturn(LocalTime.parse(endTime));

        when(availability.getSlotDurationMinutes())
                .thenReturn(duration);

        return availability;
    }

    // 1. Available dates should be returned successfully.
    @Test
    void getAvailableDatesShouldReturnFutureDates() {

        Long doctorId = 1L;

        List<LocalDate> dates = List.of(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(2)
        );

        mockApprovedDoctor(doctorId);

        when(availabilityRepository.findFutureAvailableDatesByDoctorId(
                eq(doctorId), any(LocalDate.class)))
                .thenReturn(dates);

        List<LocalDate> result =
                availabilityService.getAvailableDates(doctorId);

        assertEquals(2, result.size());
        assertEquals(dates, result);

        verify(availabilityRepository)
                .findFutureAvailableDatesByDoctorId(
                        eq(doctorId), any(LocalDate.class));
    }

    // 2. Null doctor ID should be rejected.
    @Test
    void getAvailableDatesShouldRejectNullDoctorId() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.getAvailableDates(null)
        );

        verifyNoInteractions(doctorRepository);
    }

    // 3. Invalid doctor ID should be rejected.
    @Test
    void getAvailableDatesShouldRejectInvalidDoctorId() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.getAvailableDates(0L)
        );

        verifyNoInteractions(doctorRepository);
    }

    // 4. Unapproved doctor should not be visible.
    @Test
    void getAvailableDatesShouldRejectUnapprovedDoctor() {

        Long doctorId = 2L;

        when(doctorRepository.findApprovedAndActiveDoctorById(
                doctorId, DoctorStatus.APPROVED))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.getAvailableDates(doctorId)
        );

        verifyNoInteractions(availabilityRepository);
    }

    // 5. Correct appointment slots should be generated.
    @Test
    void getAvailableSlotsShouldGenerateCorrectSlots() {

        Long doctorId = 1L;
        LocalDate date = LocalDate.now().plusDays(1);

        mockApprovedDoctor(doctorId);

        DoctorAvailability availability =
                mockAvailability("09:00", "11:00", 30);

        when(availabilityRepository
                .findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                        doctorId, date))
                .thenReturn(List.of(availability));

        when(appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        eq(doctorId), eq(date), anyList()))
                .thenReturn(List.of());

        List<AvailableTimeSlotResponse> result =
                availabilityService.getAvailableSlots(doctorId, date);

        assertEquals(4, result.size());

        assertEquals(LocalTime.of(9, 0), result.get(0).getStartTime());
        assertEquals(LocalTime.of(9, 30), result.get(0).getEndTime());

        assertEquals(LocalTime.of(9, 30), result.get(1).getStartTime());
        assertEquals(LocalTime.of(10, 0), result.get(1).getEndTime());

        assertEquals(LocalTime.of(10, 0), result.get(2).getStartTime());
        assertEquals(LocalTime.of(10, 30), result.get(2).getEndTime());

        assertEquals(LocalTime.of(10, 30), result.get(3).getStartTime());
        assertEquals(LocalTime.of(11, 0), result.get(3).getEndTime());
    }

    // 6. Booked slots should not be returned.
    @Test
    void getAvailableSlotsShouldExcludeBookedSlots() {

        Long doctorId = 1L;
        LocalDate date = LocalDate.now().plusDays(1);

        mockApprovedDoctor(doctorId);

        DoctorAvailability availability =
                mockAvailability("09:00", "11:00", 30);

        when(availabilityRepository
                .findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                        doctorId, date))
                .thenReturn(List.of(availability));

        Appointment bookedAppointment = mock(Appointment.class);

        when(bookedAppointment.getStartTime())
                .thenReturn(LocalTime.of(9, 30));

        when(appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        eq(doctorId), eq(date), anyList()))
                .thenReturn(List.of(bookedAppointment));

        List<AvailableTimeSlotResponse> result =
                availabilityService.getAvailableSlots(doctorId, date);

        assertEquals(3, result.size());

        assertEquals(LocalTime.of(9, 0), result.get(0).getStartTime());
        assertEquals(LocalTime.of(10, 0), result.get(1).getStartTime());
        assertEquals(LocalTime.of(10, 30), result.get(2).getStartTime());
    }

    // 7. Incomplete slots should not be generated.
    @Test
    void getAvailableSlotsShouldNotGenerateIncompleteSlots() {

        Long doctorId = 1L;
        LocalDate date = LocalDate.now().plusDays(1);

        mockApprovedDoctor(doctorId);

        DoctorAvailability availability =
                mockAvailability("09:00", "10:50", 30);

        when(availabilityRepository
                .findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                        doctorId, date))
                .thenReturn(List.of(availability));

        when(appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        eq(doctorId), eq(date), anyList()))
                .thenReturn(List.of());

        List<AvailableTimeSlotResponse> result =
                availabilityService.getAvailableSlots(doctorId, date);

        assertEquals(3, result.size());

        assertEquals(
                LocalTime.of(10, 30),
                result.get(2).getEndTime()
        );
    }

    // 8. No availability should return an empty list.
    @Test
    void getAvailableSlotsShouldReturnEmptyListWhenNoAvailabilityExists() {

        Long doctorId = 1L;
        LocalDate date = LocalDate.now().plusDays(1);

        mockApprovedDoctor(doctorId);

        when(availabilityRepository
                .findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
                        doctorId, date))
                .thenReturn(List.of());

        when(appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndStatusInOrderByStartTimeAsc(
                        eq(doctorId), eq(date), anyList()))
                .thenReturn(List.of());

        List<AvailableTimeSlotResponse> result =
                availabilityService.getAvailableSlots(doctorId, date);

        assertTrue(result.isEmpty());
    }

    // 9. Null date should be rejected.
    @Test
    void getAvailableSlotsShouldRejectNullDate() {

        Long doctorId = 1L;

        mockApprovedDoctor(doctorId);

        assertThrows(
                BadRequestException.class,
                () -> availabilityService.getAvailableSlots(
                        doctorId, null)
        );

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(appointmentRepository);
    }

    // 10. Past date should be rejected.
    @Test
    void getAvailableSlotsShouldRejectPastDate() {

        Long doctorId = 1L;
        LocalDate pastDate = LocalDate.now().minusDays(1);

        mockApprovedDoctor(doctorId);

        assertThrows(
                BadRequestException.class,
                () -> availabilityService.getAvailableSlots(
                        doctorId, pastDate)
        );

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(appointmentRepository);
    }

    // 11. Invalid doctor should be rejected.
    @Test
    void getAvailableSlotsShouldRejectInvalidDoctor() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.getAvailableSlots(
                        0L, LocalDate.now().plusDays(1))
        );

        verifyNoInteractions(doctorRepository);
        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(appointmentRepository);
    }

    // 12. Rejected doctor should not be visible.
    @Test
    void getAvailableSlotsShouldRejectRejectedDoctor() {

        Long doctorId = 2L;
        LocalDate date = LocalDate.now().plusDays(1);

        when(doctorRepository.findApprovedAndActiveDoctorById(
                doctorId, DoctorStatus.APPROVED))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.getAvailableSlots(
                        doctorId, date)
        );

        verifyNoInteractions(availabilityRepository);
        verifyNoInteractions(appointmentRepository);
    }
}
