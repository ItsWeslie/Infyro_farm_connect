package com.infyro.ifc.controller.contact;

import com.infyro.ifc.api.APIConstants;
import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.exception.EmailDeliveryException;
import com.infyro.ifc.service.email.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contact-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.contact.team-email=team@example.invalid",
        "app.cors.allowed-origin=http://localhost:5173"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContactIntegrationTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private EmailService emailService;

    @Test
    void publicSubmissionSendsTeamNotificationBeforeAcknowledgement() throws Exception {
        mvc.perform(submit("192.0.2.101", body("visitor@example.com"))
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        ArgumentCaptor<EmailMessage> messages = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService, times(2)).sendEmail(messages.capture());
        EmailMessage team = messages.getAllValues().getFirst();
        EmailMessage acknowledgement = messages.getAllValues().getLast();
        assertEquals("team@example.invalid", team.to());
        assertEquals("visitor@example.com", team.replyTo());
        assertEquals("visitor@example.com", acknowledgement.to());
        assertEquals("team@example.invalid", acknowledgement.replyTo());
    }

    @Test
    void invalidRequestDoesNotSendEmail() throws Exception {
        mvc.perform(submit("192.0.2.102", """
                {"name":"","email":"invalid","subject":"Other","message":" "}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(emailService);
    }

    @Test
    void unsupportedSubjectIsRejected() throws Exception {
        mvc.perform(submit("192.0.2.103", """
                {"name":"Visitor","email":"visitor@example.com","subject":"Unknown","message":"Question"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
        verifyNoInteractions(emailService);
    }

    @Test
    void emailLimitAppliesAcrossDifferentIps() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(submit("192.0.2." + (110 + i), body("limited@example.com")))
                    .andExpect(status().isOk());
        }
        assertLimited(submit("192.0.2.114", body("limited@example.com")));
        verify(emailService, times(6)).sendEmail(any());
    }

    @Test
    void ipLimitAppliesAcrossDifferentEmails() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(submit("192.0.2.120", body("visitor" + i + "@example.com")))
                    .andExpect(status().isOk());
        }
        assertLimited(submit("192.0.2.120", body("extra@example.com")));
        verify(emailService, times(10)).sendEmail(any());
    }

    @Test
    void teamDeliveryFailureReturnsServiceUnavailable() throws Exception {
        doThrow(new EmailDeliveryException("Mail unavailable", new IllegalStateException()))
                .when(emailService).sendEmail(any());
        mvc.perform(submit("192.0.2.130", body("failed@example.com")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EMAIL_DELIVERY_FAILED"));
        verify(emailService, times(1)).sendEmail(any());
    }

    @Test
    void acknowledgementFailureDoesNotRejectAcceptedSubmission() throws Exception {
        doNothing().doThrow(new EmailDeliveryException("Mail unavailable", new IllegalStateException()))
                .when(emailService).sendEmail(any());
        mvc.perform(submit("192.0.2.131", body("accepted@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty());
        verify(emailService, times(2)).sendEmail(any());
    }

    @Test
    void otherMethodsAndProtectedEndpointsRemainUnauthorized() throws Exception {
        mvc.perform(get(APIConstants.CONTACT)).andExpect(status().isUnauthorized());
        mvc.perform(put(APIConstants.CONTACT).contentType(MediaType.APPLICATION_JSON)
                        .content(body("visitor@example.com")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(APIConstants.OVERVIEW + APIConstants.Overview.CARDS))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(emailService);
    }

    @Test
    void existingFrontendOriginCanPreflightContactPost() throws Exception {
        mvc.perform(options(APIConstants.CONTACT)
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:5173"));
        verifyNoInteractions(emailService);
    }

    @Test
    void unapprovedBrowserOriginIsRejected() throws Exception {
        mvc.perform(submit("192.0.2.140", body("visitor@example.com"))
                        .header(HttpHeaders.ORIGIN, "https://unapproved.example"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(emailService);
    }

    private MockHttpServletRequestBuilder submit(String ip, String body) {
        return post(APIConstants.CONTACT).with(request -> {
            request.setRemoteAddr(ip);
            return request;
        }).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String body(String email) {
        return """
                {"name":"Visitor","email":"%s","subject":"Product support","message":"Question about crops."}
                """.formatted(email);
    }

    private void assertLimited(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }
}
