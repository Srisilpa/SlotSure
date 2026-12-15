package com.slotsure.repository;

import com.slotsure.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing {@link Doctor} entities.
 */
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
}
