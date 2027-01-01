
package com.slotsure.repository;

import com.slotsure.entity.Patient;
import java.util.List;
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
    Optional<Patient> findByUserId(Long userId);
    /**
     * Retrieves all patients with their linked user details.
     */
    @Query("""
        SELECT p FROM Patient p
        JOIN FETCH p.user
        ORDER BY p.id DESC
        """)
    List<Patient> findAllWithUser();

    /**
     * Searches patients by full name or email, ignoring case.
     */
    @Query("""
        SELECT p FROM Patient p
        JOIN FETCH p.user
        WHERE LOWER(p.user.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
           OR LOWER(p.user.email) LIKE LOWER(CONCAT('%', :search, '%'))
        ORDER BY p.id DESC
        """)
    List<Patient> searchPatients(@Param("search") String search);
    /**
     * Finds a patient by ID with the linked user details.
     */
    @Query("""
        SELECT p FROM Patient p
        JOIN FETCH p.user
        WHERE p.id = :patientId
        """)
    Optional<Patient> findByIdWithUser(@Param("patientId") Long patientId);
}
