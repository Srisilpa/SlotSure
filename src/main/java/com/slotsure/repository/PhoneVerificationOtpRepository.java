
package com.slotsure.repository;

import com.slotsure.entity.PhoneVerificationOtp;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PhoneVerificationOtpRepository
        extends JpaRepository<PhoneVerificationOtp, Long> {

    Optional<PhoneVerificationOtp> findByUser_Id(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT otp
            FROM PhoneVerificationOtp otp
            WHERE otp.user.id = :userId
            """)
    Optional<PhoneVerificationOtp> findByUserIdForUpdate(
            @Param("userId") Long userId
    );
}
