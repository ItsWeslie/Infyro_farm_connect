package com.infyro.ifc.exception;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import com.infyro.ifc.dto.api.ApiErrorResponse;
import com.infyro.ifc.dto.api.ApiFieldError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.AuthenticationException;

import java.util.List;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthenticationException(AuthenticationException e) {
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid email or password");
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleUserNotFoundException(UserNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidTokenException(InvalidTokenException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", e.getMessage());
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ApiErrorResponse> handleUserAlreadyExistsException(UserAlreadyExistsException e) {
        return error(HttpStatus.CONFLICT, "USER_ALREADY_EXISTS", e.getMessage());
    }

    @ExceptionHandler(FarmNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleFarmNotFoundException(FarmNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "FARM_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(FieldIsFullWithCropsException.class)
    public ResponseEntity<ApiErrorResponse> handleFieldIsFullWithCropsException(FieldIsFullWithCropsException e) {
        return error(HttpStatus.BAD_REQUEST, "FIELD_FULL", e.getMessage());
    }

    @ExceptionHandler(FieldNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleFieldNotFoundException(FieldNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "FIELD_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(MethodArgumentNotValidException e) {
        List<ApiFieldError> fieldErrors = e.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new ApiFieldError(
                        fieldError.getField(),
                        fieldError.getDefaultMessage() == null ? "Invalid value" : fieldError.getDefaultMessage()))
                .toList();

        return ResponseEntity.badRequest().body(new ApiErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                "Request validation failed",
                fieldErrors));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(e.getHeaders())
                .body(new ApiErrorResponse(
                        HttpStatus.METHOD_NOT_ALLOWED.value(),
                        "METHOD_NOT_ALLOWED",
                        "Request method '" + e.getMethod() + "' is not supported",
                        List.of()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleArgumentTypeMismatch(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST",
                "Invalid request parameter: " + e.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Request body is missing or malformed");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatusException(ResponseStatusException e) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
        String code = switch (status) {

            case BAD_REQUEST -> "BAD_REQUEST";

            case UNAUTHORIZED -> "UNAUTHORIZED";

            case FORBIDDEN -> "FORBIDDEN";

            case NOT_FOUND -> "NOT_FOUND";

            case CONFLICT -> "CONFLICT";

            case TOO_MANY_REQUESTS -> "TOO_MANY_REQUESTS";

            case SERVICE_UNAVAILABLE -> "SERVICE_UNAVAILABLE";

            default -> "REQUEST_FAILED";
        };
        String message = e.getReason() == null ? status.getReasonPhrase() : e.getReason();
        return error(status, code, message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(Exception e) {
        log.error("Unhandled API exception", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred");
    }

    @ExceptionHandler(CropPlantingNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCropPlantingNotFoundException(
            CropPlantingNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "CROP_PLANTING_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(ExpenseNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleExpenseNotFoundException(ExpenseNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "EXPENSE_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(HarvestRecordNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleHarvestRecordNotFoundException(HarvestRecordNotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "HARVEST_RECORD_NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflictException(ConflictException e) {
        return error(HttpStatus.CONFLICT, "CONFLICT", e.getMessage());
    }

    @ExceptionHandler(EmailDeliveryException.class)
    public ResponseEntity<ApiErrorResponse> handleEmailDeliveryException(EmailDeliveryException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE,
                "EMAIL_DELIVERY_FAILED",
                "Unable to deliver email at this time");
    }

    @ExceptionHandler(InvalidOtpException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidOtpException(InvalidOtpException e) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_OTP", e.getMessage());
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                status.value(),
                code,
                message == null || message.isBlank() ? status.getReasonPhrase() : message,
                List.of()));
    }
}
