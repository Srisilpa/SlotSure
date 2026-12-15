package com.slotsure.repository;

import com.slotsure.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing {@link Patient} entities.
 */
public interface PatientRepository extends JpaRepository<Patient, Long> {
}
