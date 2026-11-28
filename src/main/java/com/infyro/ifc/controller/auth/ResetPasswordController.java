package com.infyro.ifc.controller.auth;

import com.infyro.ifc.api.APIConstants;
import com.infyro.ifc.dto.api.ApiResponse;
import com.infyro.ifc.dto.auth.ForgotPasswordRequest;
import com.infyro.ifc.dto.auth.NewPasswordRequest;
import com.infyro.ifc.dto.auth.VerifyOtpRequest;
import com.infyro.ifc.dto.auth.VerifyOtpResponse;
import com.infyro.ifc.security.TokenCookieService;
import com.infyro.ifc.service.passwordreset.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping(APIConstants.AUTH)
@RequiredArgsConstructor
public class ResetPasswordController {

    private final PasswordResetService passwordResetService;
    private final TokenCookieService tokenCookieService;


    @PostMapping(APIConstants.Auth.FORGOT_PASSWORD)
    public ResponseEntity<ApiResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest servletRequest
    ) {

        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .body(passwordResetService.forgotPassword(
                        request,
                        servletRequest
                ));
    }


    @PostMapping(APIConstants.Auth.VERIFY_OTP)
    public ResponseEntity<VerifyOtpResponse> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletRequest servletRequest
    ) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(passwordResetService.verifyOtp(
                        request,
                        servletRequest
                ));
    }


    @PostMapping(APIConstants.Auth.RESET_PASSWORD)
    public ResponseEntity<ApiResponse> resetPassword(
            @Valid @RequestBody NewPasswordRequest request,
            HttpServletRequest servletRequest
    ) {

        ApiResponse response = passwordResetService.resetPassword(
                request,
                servletRequest
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.SET_COOKIE,
                        tokenCookieService.clearRefreshCookie()
                                .toString()
                )
                .header(
                        HttpHeaders.SET_COOKIE,
                        tokenCookieService.clearCsrfCookie()
                                .toString()
                )
                .body(response);
    }
}