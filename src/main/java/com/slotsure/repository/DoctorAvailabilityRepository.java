
package com.slotsure.repository;

import com.slotsure.entity.DoctorAvailability;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for managing DoctorAvailability records.
 */
public interface DoctorAvailabilityRepository
        extends JpaRepository<DoctorAvailability, Long> {

    // Find all availability records of a doctor.
    List<DoctorAvailability> findByDoctorIdOrderByAvailableDateAscStartTimeAsc(
            Long doctorId);

    // Find availability records for a doctor on a specific date.
    List<DoctorAvailability> findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
            Long doctorId, LocalDate availableDate);

    // Find all distinct available dates of a doctor.
    @Query("""
        SELECT DISTINCT a.availableDate
        FROM DoctorAvailability a
        WHERE a.doctor.id = :doctorId
        ORDER BY a.availableDate ASC
        """)
    List<LocalDate> findDistinctAvailableDatesByDoctorId(
            @Param("doctorId") Long doctorId);

    // Find an availability record along with its doctor.
    @Query("""
        SELECT a
        FROM DoctorAvailability a
        JOIN FETCH a.doctor
        WHERE a.id = :id
        """)
    Optional<DoctorAvailability> findByIdWithDoctor(
            @Param("id") Long id);

    // Find future available dates of a doctor.
    @Query("""
        SELECT DISTINCT a.availableDate
        FROM DoctorAvailability a
        WHERE a.doctor.id = :doctorId
        AND a.availableDate >= :today
        ORDER BY a.availableDate ASC
        """)
    List<LocalDate> findFutureAvailableDatesByDoctorId(
            @Param("doctorId") Long doctorId,
            @Param("today") LocalDate today);
}
