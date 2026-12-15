package com.slotsure.dto;

import com.slotsure.entity.Role;

/**
 * Response payload returned after a successful user registration.
 */
public class RegisterResponse {

    private Long userId;
    private Long profileId;
    private String fullName;
    private String email;
    private Role role;
    private String message;

    public RegisterResponse() {
    }

    public RegisterResponse(Long userId, Long profileId, String fullName, String email, Role role, String message) {
        this.userId = userId;
        this.profileId = profileId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.message = message;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProfileId() {
        return profileId;
    }

    public void setProfileId(Long profileId) {
        this.profileId = profileId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
