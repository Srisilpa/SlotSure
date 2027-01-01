package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.dto.DoctorApplicationResponse;
import com.slotsure.dto.DoctorStatusUpdateResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.BadRequestException;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    private AdminService adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(doctorRepository);
    }

    @Test
    void getPendingDoctors_returnsMappedList() {
        Doctor pendingDoctor = createDoctor(10L, 1L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.PENDING, false);
        when(doctorRepository.findAllWithUserByStatus(DoctorStatus.PENDING)).thenReturn(List.of(pendingDoctor));

        List<DoctorApplicationResponse> results = adminService.getPendingDoctors();

        assertThat(results).hasSize(1);
        DoctorApplicationResponse item = results.get(0);
        assertThat(item.getDoctorId()).isEqualTo(10L);
        assertThat(item.getUserId()).isEqualTo(1L);
        assertThat(item.getFullName()).isEqualTo("Dr. Asha Rao");
        assertThat(item.getEmail()).isEqualTo("asha@slotsure.com");
        assertThat(item.getStatus()).isEqualTo(DoctorStatus.PENDING);
        assertThat(item.isActive()).isFalse();
    }

    @Test
    void getDoctorApplication_returnsDoctorDetails_andThrowsWhenNotFound() {
        Doctor doctor = createDoctor(10L, 1L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.PENDING, false);
        when(doctorRepository.findByIdWithUser(10L)).thenReturn(Optional.of(doctor));
        when(doctorRepository.findByIdWithUser(99L)).thenReturn(Optional.empty());

        DoctorApplicationResponse response = adminService.getDoctorApplication(10L);
        assertThat(response.getDoctorId()).isEqualTo(10L);
        assertThat(response.getSpecialization()).isEqualTo("Cardiology");

        assertThatThrownBy(() -> adminService.getDoctorApplication(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void approveDoctor_setsApprovedAndActiveTrue_whenPending() {
        Doctor doctor = createDoctor(10L, 1L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.PENDING, false);
        when(doctorRepository.findByIdWithUser(10L)).thenReturn(Optional.of(doctor));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DoctorStatusUpdateResponse response = adminService.approveDoctor(10L);

        assertThat(doctor.getStatus()).isEqualTo(DoctorStatus.APPROVED);
        assertThat(doctor.isActive()).isTrue();
        assertThat(response.getStatus()).isEqualTo(DoctorStatus.APPROVED);
        assertThat(response.isActive()).isTrue();
        assertThat(response.getMessage()).contains("approved");
    }

    @Test
    void rejectDoctor_setsRejectedAndActiveFalse_whenPending() {
        Doctor doctor = createDoctor(10L, 1L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.PENDING, false);
        when(doctorRepository.findByIdWithUser(10L)).thenReturn(Optional.of(doctor));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DoctorStatusUpdateResponse response = adminService.rejectDoctor(10L);

        assertThat(doctor.getStatus()).isEqualTo(DoctorStatus.REJECTED);
        assertThat(doctor.isActive()).isFalse();
        assertThat(response.getStatus()).isEqualTo(DoctorStatus.REJECTED);
        assertThat(response.isActive()).isFalse();
        assertThat(response.getMessage()).contains("rejected");
    }

    @Test
    void approveOrReject_throwsBadRequest_whenDoctorIsNotPending() {
        Doctor approvedDoctor = createDoctor(10L, 1L, "Dr. Asha Rao", "asha@slotsure.com",
                DoctorStatus.APPROVED, true);
        Doctor rejectedDoctor = createDoctor(11L, 2L, "Dr. Kabir", "kabir@slotsure.com",
                DoctorStatus.REJECTED, false);

        when(doctorRepository.findByIdWithUser(10L)).thenReturn(Optional.of(approvedDoctor));
        when(doctorRepository.findByIdWithUser(11L)).thenReturn(Optional.of(rejectedDoctor));

        assertThatThrownBy(() -> adminService.approveDoctor(10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PENDING");
        assertThatThrownBy(() -> adminService.rejectDoctor(10L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PENDING");
        assertThatThrownBy(() -> adminService.approveDoctor(11L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("PENDING");

        verify(doctorRepository, never()).save(any(Doctor.class));
    }
    

@Test
void approveOrReject_throwsBadRequest_whenDoctorIsDeleted() {
    Doctor deletedDoctor = createDoctor(
            12L, 3L, "Dr. Deleted", "deleted-doctor@slotsure.invalid",
            DoctorStatus.PENDING, false
    );

    deletedDoctor.getUser().setDeletedAt(LocalDateTime.now());

    when(doctorRepository.findByIdWithUser(12L))
            .thenReturn(Optional.of(deletedDoctor));

    assertThatThrownBy(() -> adminService.approveDoctor(12L))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Deleted doctor accounts");

    assertThatThrownBy(() -> adminService.rejectDoctor(12L))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Deleted doctor accounts");

    verify(doctorRepository, never()).save(any(Doctor.class));
}


    private Doctor createDoctor(Long doctorId, Long userId, String fullName, String email,
                                DoctorStatus status, boolean active) {
        User user = new User();
        user.setId(userId);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword("$2a$10$hashedPasswordShouldNeverLeak");
        user.setRole(Role.DOCTOR);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());

        Doctor doctor = new Doctor();
        doctor.setId(doctorId);
        doctor.setUser(user);
        doctor.setSpecialization("Cardiology");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(7);
        doctor.setConsultationFee(new BigDecimal("600.00"));
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctor;
    }
}
