package com.slotsure.repository;

import com.slotsure.entity.Role;
import com.slotsure.entity.User;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing {@link User} entities.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByRole(Role role);

    Optional<User> findByEmail(String email);
    
    Optional<User> findByDeletedEmail(String deletedEmail);
}
