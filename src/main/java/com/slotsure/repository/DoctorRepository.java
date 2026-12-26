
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
}
