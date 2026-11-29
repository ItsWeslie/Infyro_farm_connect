package com.infyro.ifc.controller.auth;

import com.infyro.ifc.model.User;
import com.infyro.ifc.repository.UserRepo;
import com.infyro.ifc.service.email.EmailService;
import com.infyro.ifc.service.passwordreset.PasswordResetEmailEvent;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rate-limit-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@RecordApplicationEvents
class RateLimitIntegrationTest {

    private static final String BASE = "/ifc/v1/auth";
    private static final String PASSWORD = "StrongPass1!";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepo users;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ObjectMapper mapper;
    @Autowired private ApplicationEvents events;
    @MockitoBean private EmailService emailService;

    @Test
    void loginRejectsSixthFailedAttemptAndKeepsOtherIpsIndependent() throws Exception {
        String email = "limited-login@example.com";
        createUser(email);
        String body = loginBody(email, "WrongPass1!");

        for (int i = 0; i < 5; i++) {
            mvc.perform(request("/login", "192.0.2.10", body))
                    .andExpect(status().isUnauthorized());
        }
        assertLimited(request("/login", "192.0.2.10", loginBody(email, PASSWORD)));
        mvc.perform(request("/login", "192.0.2.11", loginBody(email, PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void signupCountsRequestsEvenWhenEmailAlreadyExists() throws Exception {
        String email = "limited-signup@example.com";
        createUser(email);
        String body = """
                {"name":"Existing user","email":"%s","password":"%s"}
                """.formatted(email, PASSWORD);

        for (int i = 0; i < 5; i++) {
            mvc.perform(request("/signup", "192.0.2.20", body))
                    .andExpect(status().isConflict());
        }
        assertLimited(request("/signup", "192.0.2.20", body));
    }

    @Test
    void refreshRejectsThirtyFirstRequestWithValidCsrf() throws Exception {
        for (int i = 0; i < 30; i++) {
            mvc.perform(refreshRequest()).andExpect(status().isUnauthorized());
        }
        assertLimited(refreshRequest());
    }

    @Test
    void forgotPasswordEnforcesEmailLimitAcrossIps() throws Exception {
        String body = """
                {"email":"nonexistent-email-limit@example.com"}
                """;
        for (int i = 0; i < 3; i++) {
            mvc.perform(request("/forgot-password", "192.0.2." + (30 + i), body))
                    .andExpect(status().isAccepted());
        }
        assertLimited(request("/forgot-password", "192.0.2.34", body));
    }

    @Test
    void forgotPasswordEnforcesIpLimitAcrossEmails() throws Exception {
        for (int i = 0; i < 10; i++) {
            mvc.perform(request("/forgot-password", "192.0.2.40",
                            "{\"email\":\"missing-ip-" + i + "@example.com\"}"))
                    .andExpect(status().isAccepted());
        }
        assertLimited(request("/forgot-password", "192.0.2.40",
                "{\"email\":\"missing-ip-extra@example.com\"}"));
    }

    @Test
    void verifyOtpAndResetPasswordEnforceSubjectLimits() throws Exception {
        String otpBody = "{\"email\":\"missing-otp@example.com\",\"otp\":\"123456\"}";
        for (int i = 0; i < 10; i++) {
            mvc.perform(request("/verify-otp", "192.0.2.50", otpBody))
                    .andExpect(status().isBadRequest());
        }
        assertLimited(request("/verify-otp", "192.0.2.51", otpBody));

        String resetBody = """
                {"resetToken":"%s","newPassword":"NewStrong1!","confirmPassword":"NewStrong1!"}
                """.formatted("a".repeat(43));
        for (int i = 0; i < 5; i++) {
            mvc.perform(request("/reset-password", "192.0.2.52", resetBody))
                    .andExpect(status().isBadRequest());
        }
        assertLimited(request("/reset-password", "192.0.2.53", resetBody));
    }

    @Test
    void passwordRecoveryCompletesWithoutSendingRealEmail() throws Exception {
        String email = "recovery-flow@example.com";
        createUser(email);

        mvc.perform(request("/forgot-password", "192.0.2.60",
                        "{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());
        PasswordResetEmailEvent event = events.stream(PasswordResetEmailEvent.class)
                .filter(item -> item.email().equals(email))
                .findFirst().orElseThrow();
        verify(emailService, timeout(5000)).sendEmail(any());

        String verifyBody = """
                {"email":"%s","otp":"%s"}
                """.formatted(email, event.otp());
        var response = mvc.perform(request("/verify-otp", "192.0.2.60", verifyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").isNotEmpty())
                .andReturn();
        String token = mapper.readTree(response.getResponse().getContentAsString())
                .get("resetToken").asText();

        String resetBody = """
                {"resetToken":"%s","newPassword":"NewStrong1!","confirmPassword":"NewStrong1!"}
                """.formatted(token);
        mvc.perform(request("/reset-password", "192.0.2.60", resetBody))
                .andExpect(status().isOk());
        mvc.perform(request("/login", "192.0.2.60", loginBody(email, PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(request("/login", "192.0.2.60", loginBody(email, "NewStrong1!")))
                .andExpect(status().isOk());
        mvc.perform(request("/reset-password", "192.0.2.60", resetBody))
                .andExpect(status().isBadRequest());
    }

    private void createUser(String email) {
        users.saveAndFlush(User.builder().username(email)
                .email(email).password(passwordEncoder.encode(PASSWORD)).build());
    }

    private MockHttpServletRequestBuilder request(String path, String ip, String body) {
        return post(BASE + path).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder refreshRequest() {
        return post(BASE + "/refresh")
                .with(request -> {
                    request.setRemoteAddr("192.0.2.25");
                    return request;
                })
                .header("Origin", "http://localhost:5173")
                .header("X-XSRF-TOKEN", "test-csrf")
                .cookie(new Cookie("XSRF-TOKEN", "test-csrf"));
    }

    private String loginBody(String email, String password) {
        return """
                {"email":"%s","password":"%s","loginType":"jwt"}
                """.formatted(email, password);
    }

    private void assertLimited(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.message").value("Too many requests"));
    }
}
