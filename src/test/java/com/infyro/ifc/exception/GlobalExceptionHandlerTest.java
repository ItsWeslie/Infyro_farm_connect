package com.infyro.ifc.exception;

import com.infyro.ifc.dto.api.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void responseStatusExceptionPreservesStatusAndUsesStructuredBody() {
        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatusException(
                new ResponseStatusException(HttpStatus.CONFLICT, "Record already cancelled"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().status());
        assertEquals("CONFLICT", response.getBody().code());
        assertEquals("Record already cancelled", response.getBody().message());
        assertEquals(0, response.getBody().fieldErrors().size());
    }

    @Test
    void validationFailureIncludesFieldErrors() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new ValidationRequest(), "request");
        bindingResult.addError(new FieldError(
                "request", "amount", null, false, null, null, "must be greater than zero"));
        MethodParameter parameter = new MethodParameter(
                ValidationFixture.class.getDeclaredMethod("submit", ValidationRequest.class), 0);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidationException(
                new MethodArgumentNotValidException(parameter, bindingResult));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().status());
        assertEquals("VALIDATION_ERROR", response.getBody().code());
        assertEquals("Request validation failed", response.getBody().message());
        assertEquals(1, response.getBody().fieldErrors().size());
        assertEquals("amount", response.getBody().fieldErrors().getFirst().field());
        assertEquals("must be greater than zero", response.getBody().fieldErrors().getFirst().message());
    }

    @Test
    void unsupportedMethodReturns405AndPreservesAllowHeader() {
        ResponseEntity<ApiErrorResponse> response = handler.handleMethodNotSupported(
                new HttpRequestMethodNotSupportedException("GET", List.of("POST")));

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals(Set.of(HttpMethod.POST), response.getHeaders().getAllow());
        assertNotNull(response.getBody());
        assertEquals(405, response.getBody().status());
        assertEquals("METHOD_NOT_ALLOWED", response.getBody().code());
        assertEquals("Request method 'GET' is not supported", response.getBody().message());
        assertEquals(List.of(), response.getBody().fieldErrors());
    }

    @Test
    void mvcRoutesUnsupportedMethodToStructured405Handler() throws Exception {
        MockMvcBuilders.standaloneSetup(new MethodFixture())
                .setControllerAdvice(handler)
                .build()
                .perform(get("/test/post-only"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("Request method 'GET' is not supported"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @RestController
    static class MethodFixture {
        @PostMapping("/test/post-only")
        public String submit() {
            return "ok";
        }
    }

    @Test
    void unexpectedExceptionDoesNotExposeInternalMessage() {
        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpectedException(
                new IllegalStateException("database password must not leak"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().status());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().code());
        assertEquals("An unexpected error occurred", response.getBody().message());
    }

    static class ValidationRequest {
        public String amount;
    }

    static class ValidationFixture {
        void submit(ValidationRequest request) {
        }
    }
}
