package com.infyro.ifc.controller.contact;

import com.infyro.ifc.api.APIConstants;
import com.infyro.ifc.service.email.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contact-global-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.contact.team-email=team@example.invalid",
        "app.rate-limit.contact-global.capacity=2"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContactGlobalLimitIntegrationTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private EmailService emailService;

    @Test
    void globalLimitBlocksThirdSubmissionEvenWithDifferentIpsAndEmails() throws Exception {
        mvc.perform(submit(1)).andExpect(status().isOk());
        mvc.perform(submit(2)).andExpect(status().isOk());
        mvc.perform(submit(3))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
        verify(emailService, times(4)).sendEmail(any());
    }

    private MockHttpServletRequestBuilder submit(int index) {
        return post(APIConstants.CONTACT)
                .with(request -> {
                    request.setRemoteAddr("192.0.2." + index);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Visitor","email":"visitor%d@example.com","subject":"Other","message":"Local test"}
                        """.formatted(index));
    }
}
