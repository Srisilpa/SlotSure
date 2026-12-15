package com.slotsure.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.slotsure.entity.Role;
import com.slotsure.entity.User;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = JwtSecurityFilterTest.TestProtectedController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        JwtSecurityFilterTest.TestProtectedController.class})
@TestPropertySource(properties = {
        "jwt.secret=slotsure-security-filter-test-secret-key-32-bytes",
        "jwt.expiration-ms=3600000"
})
class JwtSecurityFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DoctorAuthorizationManager doctorAuthorizationManager;

    @RestController
    static class TestProtectedController {

        @GetMapping("/api/protected/me")
        public Map<String, Object> currentUser(Authentication authentication) {
            return Map.of(
                    "email", authentication.getName(),
                    "authorities", authentication.getAuthorities().stream()
                            .map(Object::toString)
                            .toList()
            );
        }
    }

    @Test
    void protectedEndpointWithoutToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/protected/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpointWithInvalidToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/protected/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpointWithValidToken_succeedsAndPopulatesSecurityContext() throws Exception {
        User user = new User();
        user.setId(7L);
        user.setEmail("anita@example.com");
        user.setRole(Role.PATIENT);

        String token = jwtService.generateToken(user);

        mockMvc.perform(get("/api/protected/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("anita@example.com"))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_PATIENT"));
    }
}
