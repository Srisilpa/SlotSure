
package com.slotsure.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.slotsure.entity.EmailVerificationOtp;

import jakarta.persistence.LockModeType;

@Repository
public interface EmailVerificationOtpRepository
        extends JpaRepository<EmailVerificationOtp, Long> {

    Optional<EmailVerificationOtp> findByUser_Id(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmailVerificationOtp e WHERE e.user.id = :userId")
    Optional<EmailVerificationOtp> findByUserIdForUpdate(
            @Param("userId") Long userId
    );
}
