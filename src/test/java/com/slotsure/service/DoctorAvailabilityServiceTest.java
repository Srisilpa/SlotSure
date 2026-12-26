package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.dto.DoctorAvailabilityRequest;
import com.slotsure.dto.DoctorAvailabilityResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorAvailability;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.AccountStatusException;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ConflictException;
import com.slotsure.exception.ForbiddenException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorAvailabilityRepository;
import com.slotsure.repository.DoctorRepository;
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

@ExtendWith(MockitoExtension.class)
class DoctorAvailabilityServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorAvailabilityRepository availabilityRepository;

    private DoctorAvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new DoctorAvailabilityService(doctorRepository, availabilityRepository);
    }

    @Test
    void addAvailability_succeedsForApprovedActiveDoctor() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, futureDate))
                .thenReturn(List.of());
        when(availabilityRepository.save(any(DoctorAvailability.class))).thenAnswer(invocation -> {
            DoctorAvailability saved = invocation.getArgument(0);
            saved.setId(100L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });

        DoctorAvailabilityRequest request = buildRequest(futureDate, LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        DoctorAvailabilityResponse response = service.addAvailability("doctor@slotsure.com", request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getDoctorId()).isEqualTo(10L);
        assertThat(response.getAvailableDate()).isEqualTo(futureDate);
        assertThat(response.getStartTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(response.getEndTime()).isEqualTo(LocalTime.of(12, 0));
        assertThat(response.getSlotDurationMinutes()).isEqualTo(30);
    }

    @Test
    void addAvailability_allowsBackToBackNonOverlappingWindow() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);
        DoctorAvailability morning = createAvailability(1L, doctor, futureDate,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, futureDate))
                .thenReturn(List.of(morning));
        when(availabilityRepository.save(any(DoctorAvailability.class))).thenAnswer(invocation -> {
            DoctorAvailability saved = invocation.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        DoctorAvailabilityRequest afternoon = buildRequest(futureDate, LocalTime.of(12, 0), LocalTime.of(15, 0), 30);
        DoctorAvailabilityResponse response = service.addAvailability("doctor@slotsure.com", afternoon);

        assertThat(response.getId()).isEqualTo(2L);
        assertThat(response.getStartTime()).isEqualTo(LocalTime.of(12, 0));
    }

    @Test
    void addAvailability_rejectsPastDate() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

        DoctorAvailabilityRequest request = buildRequest(
                LocalDate.now().minusDays(1), LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");

        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void addAvailability_rejectsInvalidTimeRanges() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(1);
        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

        DoctorAvailabilityRequest equalTimes = buildRequest(futureDate, LocalTime.of(10, 0), LocalTime.of(10, 0), 30);
        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", equalTimes))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Start time must be before end time");

        DoctorAvailabilityRequest reversedTimes = buildRequest(futureDate, LocalTime.of(14, 0), LocalTime.of(11, 0), 30);
        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", reversedTimes))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Start time must be before end time");

        DoctorAvailabilityRequest windowTooShort = buildRequest(futureDate, LocalTime.of(9, 0), LocalTime.of(9, 15), 30);
        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", windowTooShort))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("slot duration");
    }

    @Test
    void addAvailability_rejectsInvalidSlotDuration() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(1);
        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));

        DoctorAvailabilityRequest zeroDuration = buildRequest(futureDate, LocalTime.of(9, 0), LocalTime.of(12, 0), 0);
        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", zeroDuration))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("greater than 0");

        DoctorAvailabilityRequest negativeDuration = buildRequest(futureDate, LocalTime.of(9, 0), LocalTime.of(12, 0), -15);
        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", negativeDuration))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("greater than 0");
    }

    @Test
    void addAvailability_rejectsDuplicateAvailability() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);
        DoctorAvailability existing = createAvailability(1L, doctor, futureDate,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, futureDate))
                .thenReturn(List.of(existing));

        DoctorAvailabilityRequest duplicate = buildRequest(futureDate, LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", duplicate))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void addAvailability_rejectsOverlappingAvailability() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);
        DoctorAvailability existing = createAvailability(1L, doctor, futureDate,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, futureDate))
                .thenReturn(List.of(existing));

        DoctorAvailabilityRequest overlapping = buildRequest(futureDate, LocalTime.of(11, 0), LocalTime.of(13, 0), 30);

        assertThatThrownBy(() -> service.addAvailability("doctor@slotsure.com", overlapping))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("overlaps");
    }

    @Test
    void viewAvailabilities_returnsAllByDoctorByDateAndDistinctDates() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate date1 = LocalDate.now().plusDays(1);
        LocalDate date2 = LocalDate.now().plusDays(3);
        DoctorAvailability slot1 = createAvailability(1L, doctor, date1, LocalTime.of(9, 0), LocalTime.of(12, 0), 30);
        DoctorAvailability slot2 = createAvailability(2L, doctor, date2, LocalTime.of(14, 0), LocalTime.of(17, 0), 20);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdOrderByAvailableDateAscStartTimeAsc(10L))
                .thenReturn(List.of(slot1, slot2));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, date1))
                .thenReturn(List.of(slot1));
        when(availabilityRepository.findDistinctAvailableDatesByDoctorId(10L))
                .thenReturn(List.of(date1, date2));

        assertThat(service.getMyAvailabilities("doctor@slotsure.com")).hasSize(2);
        assertThat(service.getMyAvailabilityByDate("doctor@slotsure.com", date1)).hasSize(1);
        assertThat(service.getMyAvailableDates("doctor@slotsure.com")).containsExactly(date1, date2);
    }

    @Test
    void updateAvailability_updatesOwnRecordExcludingSelfFromOverlapCheck() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);
        DoctorAvailability existing = createAvailability(5L, doctor, futureDate,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByIdWithDoctor(5L)).thenReturn(Optional.of(existing));
        when(availabilityRepository.findByDoctorIdAndAvailableDateOrderByStartTimeAsc(10L, futureDate))
                .thenReturn(List.of(existing));
        when(availabilityRepository.save(any(DoctorAvailability.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DoctorAvailabilityRequest updateRequest = buildRequest(futureDate, LocalTime.of(10, 0), LocalTime.of(13, 0), 20);
        DoctorAvailabilityResponse updated = service.updateAvailability("doctor@slotsure.com", 5L, updateRequest);

        assertThat(updated.getStartTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(updated.getEndTime()).isEqualTo(LocalTime.of(13, 0));
        assertThat(updated.getSlotDurationMinutes()).isEqualTo(20);
    }

    @Test
    void deleteAvailability_deletesOwnRecord_andThrowsWhenMissing() {
        Doctor doctor = createDoctor(10L, "doctor@slotsure.com", DoctorStatus.APPROVED, true, true);
        DoctorAvailability existing = createAvailability(5L, doctor, LocalDate.now().plusDays(2),
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor@slotsure.com")).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByIdWithDoctor(5L)).thenReturn(Optional.of(existing));
        when(availabilityRepository.findByIdWithDoctor(999L)).thenReturn(Optional.empty());

        service.deleteAvailability("doctor@slotsure.com", 5L);
        verify(availabilityRepository).delete(existing);

        assertThatThrownBy(() -> service.deleteAvailability("doctor@slotsure.com", 999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void modifyAvailability_blocksAnotherDoctorWithForbiddenException() {
        Doctor requester = createDoctor(10L, "doctor1@slotsure.com", DoctorStatus.APPROVED, true, true);
        Doctor owner = createDoctor(20L, "doctor2@slotsure.com", DoctorStatus.APPROVED, true, true);
        LocalDate futureDate = LocalDate.now().plusDays(2);
        DoctorAvailability otherAvailability = createAvailability(5L, owner, futureDate,
                LocalTime.of(9, 0), LocalTime.of(12, 0), 30);

        when(doctorRepository.findWithUserByUserEmail("doctor1@slotsure.com")).thenReturn(Optional.of(requester));
        when(availabilityRepository.findByIdWithDoctor(5L)).thenReturn(Optional.of(otherAvailability));

        DoctorAvailabilityRequest request = buildRequest(futureDate, LocalTime.of(10, 0), LocalTime.of(11, 0), 30);

        assertThatThrownBy(() -> service.updateAvailability("doctor1@slotsure.com", 5L, request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("another doctor");

        assertThatThrownBy(() -> service.deleteAvailability("doctor1@slotsure.com", 5L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("another doctor");

        verify(availabilityRepository, never()).delete(any());
        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void availabilityOperations_blockUnapprovedAndInactiveDoctors() {
        Doctor pendingDoctor = createDoctor(11L, "pending@slotsure.com", DoctorStatus.PENDING, false, true);
        Doctor rejectedDoctor = createDoctor(12L, "rejected@slotsure.com", DoctorStatus.REJECTED, false, true);
        Doctor inactiveDoctor = createDoctor(13L, "inactive@slotsure.com", DoctorStatus.APPROVED, false, true);

        when(doctorRepository.findWithUserByUserEmail("pending@slotsure.com")).thenReturn(Optional.of(pendingDoctor));
        when(doctorRepository.findWithUserByUserEmail("rejected@slotsure.com")).thenReturn(Optional.of(rejectedDoctor));
        when(doctorRepository.findWithUserByUserEmail("inactive@slotsure.com")).thenReturn(Optional.of(inactiveDoctor));

        DoctorAvailabilityRequest request = buildRequest(
                LocalDate.now().plusDays(1), LocalTime.of(9, 0), LocalTime.of(11, 0), 30);

        assertThatThrownBy(() -> service.addAvailability("pending@slotsure.com", request))
                .isInstanceOf(AccountStatusException.class)
                .hasMessageContaining("approved");

        assertThatThrownBy(() -> service.getMyAvailabilities("rejected@slotsure.com"))
                .isInstanceOf(AccountStatusException.class)
                .hasMessageContaining("approved");

        assertThatThrownBy(() -> service.addAvailability("inactive@slotsure.com", request))
                .isInstanceOf(AccountStatusException.class)
                .hasMessageContaining("not active");
    }

    private DoctorAvailabilityRequest buildRequest(LocalDate date, LocalTime start, LocalTime end, Integer duration) {
        DoctorAvailabilityRequest request = new DoctorAvailabilityRequest();
        request.setAvailableDate(date);
        request.setStartTime(start);
        request.setEndTime(end);
        request.setSlotDurationMinutes(duration);
        return request;
    }

    private Doctor createDoctor(Long doctorId, String email, DoctorStatus status, boolean active, boolean enabled) {
        User user = new User();
        user.setId(doctorId + 100);
        user.setFullName("Dr. Test");
        user.setEmail(email);
        user.setRole(Role.DOCTOR);
        user.setEnabled(enabled);

        Doctor doctor = new Doctor();
        doctor.setId(doctorId);
        doctor.setUser(user);
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctor;
    }

    private DoctorAvailability createAvailability(Long id, Doctor doctor, LocalDate date,
                                                  LocalTime start, LocalTime end, Integer duration) {
        DoctorAvailability availability = new DoctorAvailability();
        availability.setId(id);
        availability.setDoctor(doctor);
        availability.setAvailableDate(date);
        availability.setStartTime(start);
        availability.setEndTime(end);
        availability.setSlotDurationMinutes(duration);
        availability.setCreatedAt(LocalDateTime.now());
        return availability;
    }
}
