package com.slotsure.security;

import com.slotsure.entity.DoctorStatus;
import com.slotsure.repository.DoctorRepository;
import java.util.function.Supplier;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

/**
 * Authorizes {@code /api/doctor/**} requests only when the authenticated user holds
 * {@code ROLE_DOCTOR} and their current database profile is APPROVED, active, and enabled.
 */
@Component
public class DoctorAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final DoctorRepository doctorRepository;

    public DoctorAuthorizationManager(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authenticationSupplier,
                                       RequestAuthorizationContext context) {
        Authentication authentication = authenticationSupplier.get();
        if (authentication == null
                || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return new AuthorizationDecision(false);
        }

        boolean hasDoctorRole = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_DOCTOR".equals(authority.getAuthority()));
        if (!hasDoctorRole) {
            return new AuthorizationDecision(false);
        }

        boolean approvedDoctor = doctorRepository.findWithUserByUserEmail(authentication.getName())
                .map(doctor -> doctor.getStatus() == DoctorStatus.APPROVED
                        && doctor.isActive()
                        && doctor.getUser().isEnabled())
                .orElse(false);

        return new AuthorizationDecision(approvedDoctor);
    }
}
