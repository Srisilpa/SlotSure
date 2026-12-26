package com.slotsure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slotsure.dto.DoctorResponse;
import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import com.slotsure.exception.ResourceNotFoundException;
import com.slotsure.repository.DoctorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    private DoctorService doctorService;

    @BeforeEach
    void setUp() {
        doctorService = new DoctorService(doctorRepository);
    }

    @Test
    void getAllApprovedDoctors_returnsApprovedActiveEnabledDoctorsOnly() {
        Doctor approved = createDoctor(1L, "Dr. Asha Rao", DoctorStatus.APPROVED, true, true);
        Doctor pending = createDoctor(2L, "Dr. Pending", DoctorStatus.PENDING, false, true);
        Doctor rejected = createDoctor(3L, "Dr. Rejected", DoctorStatus.REJECTED, false, true);
        Doctor inactive = createDoctor(4L, "Dr. Inactive", DoctorStatus.APPROVED, false, true);
        Doctor disabledUser = createDoctor(5L, "Dr. Disabled", DoctorStatus.APPROVED, true, false);

        when(doctorRepository.findAllApprovedAndActiveDoctors(DoctorStatus.APPROVED))
                .thenReturn(List.of(approved, pending, rejected, inactive, disabledUser));

        List<DoctorResponse> responses = doctorService.getAllApprovedDoctors();

        verify(doctorRepository).findAllApprovedAndActiveDoctors(DoctorStatus.APPROVED);
        assertThat(responses).hasSize(1);
        DoctorResponse result = responses.get(0);
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFullName()).isEqualTo("Dr. Asha Rao");
        assertThat(result.getSpecialization()).isEqualTo("Cardiology");
        assertThat(result.getQualification()).isEqualTo("MBBS, MD");
        assertThat(result.getExperience()).isEqualTo(8);
        assertThat(result.getConsultationFee()).isEqualByComparingTo("750.00");
    }

    @Test
    void getAllApprovedDoctors_returnsEmptyListWhenNoDoctorsAvailable() {
        when(doctorRepository.findAllApprovedAndActiveDoctors(DoctorStatus.APPROVED)).thenReturn(List.of());

        List<DoctorResponse> responses = doctorService.getAllApprovedDoctors();

        assertThat(responses).isEmpty();
    }

    @Test
    void searchDoctorsBySpecialization_callsRepositoryWithTrimmedInputAndMapsAllFields() {
        Doctor approved = createDoctor(1L, "Dr. Asha Rao", DoctorStatus.APPROVED, true, true);
        when(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "Cardiology"))
                .thenReturn(List.of(approved));

        List<DoctorResponse> exactResponses = doctorService.searchDoctorsBySpecialization("Cardiology");
        List<DoctorResponse> trimmedResponses = doctorService.searchDoctorsBySpecialization("  Cardiology  ");

        verify(doctorRepository, times(2))
                .searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "Cardiology");

        for (List<DoctorResponse> responses : List.of(exactResponses, trimmedResponses)) {
            assertThat(responses).hasSize(1);
            DoctorResponse result = responses.get(0);
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getFullName()).isEqualTo("Dr. Asha Rao");
            assertThat(result.getSpecialization()).isEqualTo("Cardiology");
            assertThat(result.getQualification()).isEqualTo("MBBS, MD");
            assertThat(result.getExperience()).isEqualTo(8);
            assertThat(result.getConsultationFee()).isEqualByComparingTo("750.00");
        }
    }

    @Test
    void searchDoctorsBySpecialization_forwardsCaseInsensitiveQueryAndExcludesIneligibleDoctors() {
        Doctor approved = createDoctor(1L, "Dr. Asha Rao", DoctorStatus.APPROVED, true, true);
        Doctor pending = createDoctor(2L, "Dr. Pending", DoctorStatus.PENDING, false, true);
        Doctor rejected = createDoctor(3L, "Dr. Rejected", DoctorStatus.REJECTED, false, true);
        Doctor inactive = createDoctor(4L, "Dr. Inactive", DoctorStatus.APPROVED, false, true);
        Doctor disabledUser = createDoctor(5L, "Dr. Disabled", DoctorStatus.APPROVED, true, false);

        when(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "cArDiOlOgY"))
                .thenReturn(List.of(approved, pending, rejected, inactive, disabledUser));

        List<DoctorResponse> responses = doctorService.searchDoctorsBySpecialization("cArDiOlOgY");

        verify(doctorRepository).searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "cArDiOlOgY");
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getId()).isEqualTo(1L);
        assertThat(responses.get(0).getFullName()).isEqualTo("Dr. Asha Rao");
    }

    @Test
    void searchDoctorsBySpecialization_returnsEmptyListWhenNoDoctorsMatch() {
        when(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "Neurology"))
                .thenReturn(List.of());

        List<DoctorResponse> responses = doctorService.searchDoctorsBySpecialization("Neurology");

        verify(doctorRepository).searchApprovedAndActiveDoctorsBySpecialization(DoctorStatus.APPROVED, "Neurology");
        assertThat(responses).isEmpty();
    }

    @Test
    void searchDoctorsBySpecialization_returnsEmptyListForNullOrBlankWithoutQueryingRepository() {
        assertThat(doctorService.searchDoctorsBySpecialization(null)).isEmpty();
        assertThat(doctorService.searchDoctorsBySpecialization("")).isEmpty();
        assertThat(doctorService.searchDoctorsBySpecialization("   ")).isEmpty();

        verify(doctorRepository, never()).searchApprovedAndActiveDoctorsBySpecialization(any(), anyString());
        verify(doctorRepository, never()).findAllApprovedAndActiveDoctors(any());
    }

    @Test
    void getApprovedDoctorById_returnsMappedDoctorResponse_whenEligible() {
        Doctor approved = createDoctor(1L, "Dr. Test Kumar", DoctorStatus.APPROVED, true, true);
        when(doctorRepository.findApprovedAndActiveDoctorById(1L, DoctorStatus.APPROVED))
                .thenReturn(Optional.of(approved));

        DoctorResponse response = doctorService.getApprovedDoctorById(1L);

        verify(doctorRepository).findApprovedAndActiveDoctorById(1L, DoctorStatus.APPROVED);
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getFullName()).isEqualTo("Dr. Test Kumar");
        assertThat(response.getSpecialization()).isEqualTo("Cardiology");
        assertThat(response.getQualification()).isEqualTo("MBBS, MD");
        assertThat(response.getExperience()).isEqualTo(8);
        assertThat(response.getConsultationFee()).isEqualByComparingTo("750.00");
    }

    @Test
    void getApprovedDoctorById_throwsResourceNotFoundException_whenMissingInvalidOrIneligible() {
        Doctor pending = createDoctor(2L, "Dr. Pending", DoctorStatus.PENDING, false, true);
        Doctor rejected = createDoctor(3L, "Dr. Rejected", DoctorStatus.REJECTED, false, true);
        Doctor inactive = createDoctor(4L, "Dr. Inactive", DoctorStatus.APPROVED, false, true);
        Doctor disabledUser = createDoctor(5L, "Dr. Disabled", DoctorStatus.APPROVED, true, false);

        when(doctorRepository.findApprovedAndActiveDoctorById(999L, DoctorStatus.APPROVED)).thenReturn(Optional.empty());
        when(doctorRepository.findApprovedAndActiveDoctorById(2L, DoctorStatus.APPROVED)).thenReturn(Optional.of(pending));
        when(doctorRepository.findApprovedAndActiveDoctorById(3L, DoctorStatus.APPROVED)).thenReturn(Optional.of(rejected));
        when(doctorRepository.findApprovedAndActiveDoctorById(4L, DoctorStatus.APPROVED)).thenReturn(Optional.of(inactive));
        when(doctorRepository.findApprovedAndActiveDoctorById(5L, DoctorStatus.APPROVED)).thenReturn(Optional.of(disabledUser));

        for (Long id : List.of(999L, 2L, 3L, 4L, 5L, 0L, -1L)) {
            assertThatThrownBy(() -> doctorService.getApprovedDoctorById(id))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(String.valueOf(id));
        }
        assertThatThrownBy(() -> doctorService.getApprovedDoctorById(null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Doctor createDoctor(Long id, String fullName, DoctorStatus status, boolean active, boolean enabled) {
        User user = new User();
        user.setId(id + 100);
        user.setFullName(fullName);
        user.setEmail("doc" + id + "@slotsure.com");
        user.setPassword("$2a$10$secretHash");
        user.setRole(Role.DOCTOR);
        user.setEnabled(enabled);

        Doctor doctor = new Doctor();
        doctor.setId(id);
        doctor.setUser(user);
        doctor.setSpecialization("Cardiology");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(8);
        doctor.setConsultationFee(new BigDecimal("750.00"));
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctor;
    }
}
