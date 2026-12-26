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

    private Doctor persistDoctor(String fullName, String email, DoctorStatus status, boolean active, boolean enabled) {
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
        doctor.setSpecialization("Dermatology");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(5);
        doctor.setConsultationFee(new BigDecimal("500.00"));
        doctor.setStatus(status);
        doctor.setActive(active);
        return doctorRepository.save(doctor);
    }
}
