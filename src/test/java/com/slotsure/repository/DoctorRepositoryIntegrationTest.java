package com.slotsure.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DoctorRepositoryIntegrationTest {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void findAllApprovedAndActiveDoctors_filtersPendingRejectedInactiveAndDisabledUsers() {
        String suffix = UUID.randomUUID().toString();

        Doctor approved = persistDoctor("Dr. Approved " + suffix, "approved-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, true, true);
        Doctor pending = persistDoctor("Dr. Pending " + suffix, "pending-" + suffix + "@slotsure.com",
                DoctorStatus.PENDING, false, true);
        Doctor rejected = persistDoctor("Dr. Rejected " + suffix, "rejected-" + suffix + "@slotsure.com",
                DoctorStatus.REJECTED, false, true);
        Doctor inactive = persistDoctor("Dr. Inactive " + suffix, "inactive-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, false, true);
        Doctor disabled = persistDoctor("Dr. Disabled " + suffix, "disabled-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, true, false);

        List<Doctor> results = doctorRepository.findAllApprovedAndActiveDoctors(DoctorStatus.APPROVED);
        List<Long> returnedIds = results.stream().map(Doctor::getId).toList();

        assertThat(returnedIds).contains(approved.getId());
        assertThat(returnedIds).doesNotContain(pending.getId(), rejected.getId(), inactive.getId(), disabled.getId());

        Doctor fetchedApproved = results.stream()
                .filter(d -> d.getId().equals(approved.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(fetchedApproved.getUser().getFullName()).isEqualTo("Dr. Approved " + suffix);
    }

    @Test
    void searchApprovedAndActiveDoctorsBySpecialization_isCaseInsensitiveAndExcludesNonEligibleDoctors() {
        String suffix = UUID.randomUUID().toString();

        Doctor cardioApproved = persistDoctorWithSpecialization(
                "Dr. Cardio " + suffix, "cardio-ok-" + suffix + "@slotsure.com",
                "Cardiology", DoctorStatus.APPROVED, true, true);
        Doctor dermaApproved = persistDoctorWithSpecialization(
                "Dr. Derma " + suffix, "derma-ok-" + suffix + "@slotsure.com",
                "Dermatology", DoctorStatus.APPROVED, true, true);
        Doctor cardioPending = persistDoctorWithSpecialization(
                "Dr. Cardio Pending " + suffix, "cardio-pend-" + suffix + "@slotsure.com",
                "Cardiology", DoctorStatus.PENDING, false, true);
        Doctor cardioRejected = persistDoctorWithSpecialization(
                "Dr. Cardio Rejected " + suffix, "cardio-rej-" + suffix + "@slotsure.com",
                "Cardiology", DoctorStatus.REJECTED, false, true);
        Doctor cardioInactive = persistDoctorWithSpecialization(
                "Dr. Cardio Inactive " + suffix, "cardio-inact-" + suffix + "@slotsure.com",
                "Cardiology", DoctorStatus.APPROVED, false, true);
        Doctor cardioDisabled = persistDoctorWithSpecialization(
                "Dr. Cardio Disabled " + suffix, "cardio-dis-" + suffix + "@slotsure.com",
                "Cardiology", DoctorStatus.APPROVED, true, false);

        List<Doctor> lowerResults = doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "cardiology");
        List<Long> lowerIds = lowerResults.stream().map(Doctor::getId).toList();

        assertThat(lowerIds).contains(cardioApproved.getId());
        assertThat(lowerIds).doesNotContain(
                dermaApproved.getId(),
                cardioPending.getId(),
                cardioRejected.getId(),
                cardioInactive.getId(),
                cardioDisabled.getId());

        List<Doctor> upperResults = doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "  CARDIOLOGY  ");
        assertThat(upperResults.stream().map(Doctor::getId).toList()).contains(cardioApproved.getId());

        List<Doctor> partialResults = doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "cardio");
        List<Long> partialIds = partialResults.stream().map(Doctor::getId).toList();
        assertThat(partialIds).contains(cardioApproved.getId());
        assertThat(partialIds).doesNotContain(
                dermaApproved.getId(),
                cardioPending.getId(),
                cardioRejected.getId(),
                cardioInactive.getId(),
                cardioDisabled.getId());

        assertThat(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "NonExistentSpecialty-" + suffix)).isEmpty();
        assertThat(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "")).isEmpty();
        assertThat(doctorRepository.searchApprovedAndActiveDoctorsBySpecialization(
                DoctorStatus.APPROVED, "   ")).isEmpty();
    }

    @Test
    void findApprovedAndActiveDoctorById_returnsOnlyApprovedActiveEnabledDoctor() {
        String suffix = UUID.randomUUID().toString();

        Doctor approved = persistDoctor("Dr. Approved " + suffix, "id-approved-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, true, true);
        Doctor pending = persistDoctor("Dr. Pending " + suffix, "id-pending-" + suffix + "@slotsure.com",
                DoctorStatus.PENDING, false, true);
        Doctor rejected = persistDoctor("Dr. Rejected " + suffix, "id-rejected-" + suffix + "@slotsure.com",
                DoctorStatus.REJECTED, false, true);
        Doctor inactive = persistDoctor("Dr. Inactive " + suffix, "id-inactive-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, false, true);
        Doctor disabled = persistDoctor("Dr. Disabled " + suffix, "id-disabled-" + suffix + "@slotsure.com",
                DoctorStatus.APPROVED, true, false);

        Doctor found = doctorRepository.findApprovedAndActiveDoctorById(approved.getId(), DoctorStatus.APPROVED)
                .orElseThrow();
        assertThat(found.getId()).isEqualTo(approved.getId());
        assertThat(found.getUser().getFullName()).isEqualTo("Dr. Approved " + suffix);

        assertThat(doctorRepository.findApprovedAndActiveDoctorById(pending.getId(), DoctorStatus.APPROVED)).isEmpty();
        assertThat(doctorRepository.findApprovedAndActiveDoctorById(rejected.getId(), DoctorStatus.APPROVED)).isEmpty();
        assertThat(doctorRepository.findApprovedAndActiveDoctorById(inactive.getId(), DoctorStatus.APPROVED)).isEmpty();
        assertThat(doctorRepository.findApprovedAndActiveDoctorById(disabled.getId(), DoctorStatus.APPROVED)).isEmpty();
        assertThat(doctorRepository.findApprovedAndActiveDoctorById(Long.MAX_VALUE, DoctorStatus.APPROVED)).isEmpty();
    }

    private Doctor persistDoctor(String fullName, String email, DoctorStatus status, boolean active, boolean enabled) {
        return persistDoctorWithSpecialization(fullName, email, "Dermatology", status, active, enabled);
    }

    private Doctor persistDoctorWithSpecialization(String fullName, String email, String specialization,
                                                   DoctorStatus status, boolean active, boolean enabled) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword("$2a$10$testEncodedPasswordHash");
        user.setRole(Role.DOCTOR);
        user.setEnabled(enabled);
        user.setEmailVerified(false);
        User savedUser = userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(savedUser);
        doctor.setSpecialization(specialization);
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(5);
        doctor.setConsultationFee(new BigDecimal("500.00"));
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctorRepository.save(doctor);
    }
}
