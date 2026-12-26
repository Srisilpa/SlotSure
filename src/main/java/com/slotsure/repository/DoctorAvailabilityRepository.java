package com.slotsure.repository;

import com.slotsure.entity.DoctorAvailability;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for managing {@link DoctorAvailability} records.
 */
public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Long> {

    List<DoctorAvailability> findByDoctorIdOrderByAvailableDateAscStartTimeAsc(Long doctorId);

    List<DoctorAvailability> findByDoctorIdAndAvailableDateOrderByStartTimeAsc(Long doctorId, LocalDate availableDate);

    @Query("SELECT DISTINCT a.availableDate FROM DoctorAvailability a WHERE a.doctor.id = :doctorId ORDER BY a.availableDate ASC")
    List<LocalDate> findDistinctAvailableDatesByDoctorId(@Param("doctorId") Long doctorId);

    @Query("SELECT a FROM DoctorAvailability a JOIN FETCH a.doctor WHERE a.id = :id")
    Optional<DoctorAvailability> findByIdWithDoctor(@Param("id") Long id);
}
