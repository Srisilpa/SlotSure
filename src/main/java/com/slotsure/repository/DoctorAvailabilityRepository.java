package com.slotsure.repository;

import com.slotsure.entity.DoctorAvailability;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for managing DoctorAvailability records.
 */
public interface DoctorAvailabilityRepository
        extends JpaRepository<DoctorAvailability, Long> {

    Optional<DoctorAvailability> findByDoctorIdAndAvailableDate(
            Long doctorId,
            LocalDate availableDate);

    List<DoctorAvailability> findByDoctorId(Long doctorId);

    boolean existsByDoctorIdAndAvailableDate(
            Long doctorId,
            LocalDate availableDate);

    List<DoctorAvailability> findByDoctorIdOrderByAvailableDateAscStartTimeAsc(
            Long doctorId);

    List<DoctorAvailability> findByDoctorIdAndAvailableDateOrderByStartTimeAsc(
            Long doctorId,
            LocalDate availableDate);

    @Query("""
        SELECT DISTINCT a.availableDate
        FROM DoctorAvailability a
        WHERE a.doctor.id = :doctorId
        ORDER BY a.availableDate ASC
        """)
    List<LocalDate> findDistinctAvailableDatesByDoctorId(
            @Param("doctorId") Long doctorId);

    @Query("""
        SELECT a
        FROM DoctorAvailability a
        JOIN FETCH a.doctor
        WHERE a.id = :availabilityId
        """)
    Optional<DoctorAvailability> findByIdWithDoctor(
            @Param("availabilityId") Long availabilityId);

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

    /**
     * Locks availability records for the selected doctor and date
     * while an appointment is being booked.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM DoctorAvailability a
        WHERE a.doctor.id = :doctorId
        AND a.availableDate = :availableDate
        """)
    List<DoctorAvailability> findAndLockByDoctorIdAndAvailableDate(
            @Param("doctorId") Long doctorId,
            @Param("availableDate") LocalDate availableDate);
}
