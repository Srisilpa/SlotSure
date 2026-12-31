
package com.slotsure.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.dto.PhoneVerificationResponse;
import com.slotsure.security.DoctorAuthorizationManager;
import com.slotsure.security.JwtAuthenticationFilter;
import com.slotsure.security.JwtService;
import com.slotsure.security.SecurityConfig;
import com.slotsure.service.PhoneVerificationService;
import com.slotsure.service.AuthService;
import com.slotsure.service.EmailVerificationService;
import com.slotsure.service.PasswordResetService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PhoneVerificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class PhoneVerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PhoneVerificationService phoneVerificationService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private EmailVerificationService emailVerificationService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private DoctorAuthorizationManager doctorAuthorizationManager;

    @Test
    @WithMockUser(username = "anita@example.com", roles = "PATIENT")
    void verifyPhone_returnsOk() throws Exception {

        PhoneVerificationResponse response =
                new PhoneVerificationResponse(
                        "Phone number verified successfully");

        when(phoneVerificationService.verifyPhone(
                "anita@example.com", "123456"))
                .thenReturn(response);

        String payload = """
                {
                  "otp": "123456"
                }
                """;

        mockMvc.perform(post("/api/auth/verify-phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Phone number verified successfully"));
    }

    @Test
    @WithMockUser(username = "anita@example.com", roles = "PATIENT")
    void resendPhoneOtp_returnsOk() throws Exception {

        PhoneVerificationResponse response =
                new PhoneVerificationResponse(
                        "If your account is eligible, a phone verification OTP will be sent.");

        when(phoneVerificationService.resendPhoneOtp("anita@example.com"))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/resend-phone-otp"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("If your account is eligible, a phone verification OTP will be sent."));
    }

    @Test
    @WithMockUser(username = "anita@example.com", roles = "PATIENT")
    void verifyPhone_invalidOtp_returnsBadRequest() throws Exception {

        String payload = """
                {
                  "otp": "123"
                }
                """;

        mockMvc.perform(post("/api/auth/verify-phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "anita@example.com", roles = "PATIENT")
    void verifyPhone_missingOtp_returnsBadRequest() throws Exception {

        String payload = """
                {
                }
                """;

        mockMvc.perform(post("/api/auth/verify-phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyPhone_withoutAuthentication_returnsUnauthorized()
            throws Exception {

        String payload = """
                {
                  "otp": "123456"
                }
                """;

        mockMvc.perform(post("/api/auth/verify-phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
        .andExpect(status().isUnauthorized());
    }
}
