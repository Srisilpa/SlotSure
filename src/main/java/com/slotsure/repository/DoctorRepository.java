
package com.slotsure.repository;

import com.slotsure.entity.Doctor;
import com.slotsure.entity.DoctorStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for managing Doctor entities.
 */
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserId(Long userId);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user WHERE d.user.email = :email")
    Optional<Doctor> findWithUserByUserEmail(@Param("email") String email);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user WHERE d.status = :status ORDER BY d.id ASC")
    List<Doctor> findAllWithUserByStatus(@Param("status") DoctorStatus status);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user WHERE d.id = :id")
    Optional<Doctor> findByIdWithUser(@Param("id") Long id);

    /**
     * Retrieves all approved, active doctors whose user accounts are enabled.
     */
    @Query("""
        SELECT d FROM Doctor d
        JOIN FETCH d.user
        WHERE d.status = :status
        AND d.active = true
        AND d.user.enabled = true
        ORDER BY d.id ASC
        """)
    List<Doctor> findAllApprovedAndActiveDoctors(
            @Param("status") DoctorStatus status);

    /**
     * Searches approved, active doctors with enabled user accounts by specialization (case-insensitive).
     */
    @Query("""
        SELECT d FROM Doctor d
        JOIN FETCH d.user
        WHERE d.status = :status
        AND d.active = true
        AND d.user.enabled = true
        AND :specialization IS NOT NULL
        AND TRIM(:specialization) <> ''
        AND LOWER(d.specialization) LIKE LOWER(CONCAT('%', TRIM(:specialization), '%'))
        ORDER BY d.id ASC
        """)
    List<Doctor> searchApprovedAndActiveDoctorsBySpecialization(
            @Param("status") DoctorStatus status,
            @Param("specialization") String specialization);

    /**
     * Retrieves an approved, active doctor by ID whose user account is enabled.
     */
    @Query("""
        SELECT d FROM Doctor d
        JOIN FETCH d.user
        WHERE d.id = :id
        AND d.status = :status
        AND d.active = true
        AND d.user.enabled = true
        """)
    Optional<Doctor> findApprovedAndActiveDoctorById(
            @Param("id") Long id,
            @Param("status") DoctorStatus status);
    long countByStatus(DoctorStatus status);
    /**
     * Retrieves all doctors with their linked user details.
     */
    @Query("""
        SELECT d FROM Doctor d
        JOIN FETCH d.user
        ORDER BY d.id DESC
        """)
    List<Doctor> findAllWithUser();

    /**
     * Searches doctors by name, email, or specialization.
     */
    @Query("""
        SELECT d FROM Doctor d
        JOIN FETCH d.user
        WHERE LOWER(d.user.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
           OR LOWER(d.user.email) LIKE LOWER(CONCAT('%', :search, '%'))
           OR LOWER(d.specialization) LIKE LOWER(CONCAT('%', :search, '%'))
        ORDER BY d.id DESC
        """)
    List<Doctor> searchDoctors(@Param("search") String search);
}
