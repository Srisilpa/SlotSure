
package com.slotsure.repository;

import com.slotsure.entity.Patient;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for managing Patient entities.
 */
public interface PatientRepository extends JpaRepository<Patient, Long> {

    /**
     * Finds a patient using their linked user's email.
     */
    @Query("""
        SELECT p FROM Patient p
        JOIN FETCH p.user
        WHERE p.user.email = :email
        """)
    Optional<Patient> findByUserEmail(@Param("email") String email);
}
