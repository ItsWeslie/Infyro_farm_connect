package com.infyro.ifc.service.passwordreset;

import com.infyro.ifc.dto.api.ApiResponse;
import com.infyro.ifc.dto.auth.ForgotPasswordRequest;
import com.infyro.ifc.dto.auth.NewPasswordRequest;
import com.infyro.ifc.dto.auth.VerifyOtpRequest;
import com.infyro.ifc.dto.auth.VerifyOtpResponse;
import com.infyro.ifc.exception.InvalidOtpException;
import com.infyro.ifc.exception.InvalidTokenException;
import com.infyro.ifc.model.PasswordResetRequest;
import com.infyro.ifc.model.User;
import com.infyro.ifc.repository.PasswordResetRequestRepo;
import com.infyro.ifc.repository.UserRepo;
import com.infyro.ifc.security.RateLimitService;
import com.infyro.ifc.service.login.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepo userRepo;
    private final PasswordResetRequestRepo resetRepo;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final RateLimitService rateLimitService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${auth.password-reset.otp-lifetime:PT5M}")
    private Duration otpLifetime;

    @Value("${auth.password-reset.reset-token-lifetime:PT5M}")
    private Duration resetTokenLifetime;

    @Value("${auth.password-reset.resend-cooldown:PT60S}")
    private Duration resendCooldown;

    @Value("${auth.password-reset.max-attempts:5}")
    private int maxAttempts;


    // ==========================================
    // FORGOT PASSWORD
    // ==========================================

    @Transactional
    public ApiResponse forgotPassword(ForgotPasswordRequest request, HttpServletRequest servletRequest) {

        String email = request.email();

        checkForgotPasswordRateLimit(
                email,
                servletRequest.getRemoteAddr()
        );

        Optional<User> optionalUser =
                userRepo.findUserByEmailForUpdate(email);

        if (optionalUser.isEmpty()) {
            return forgotPasswordResponse();
        }

        User user = optionalUser.get();

        Instant now = Instant.now();

        if (isResendCooldownActive(user.getId(), now)) {
            return forgotPasswordResponse();
        }

        // Invalidate previous recovery requests.
        resetRepo.revokeActiveRequests(
                user.getId(),
                now
        );

        String otp = otpService.generateOtp();

        String otpHash = otpService.hashOtp(
                user.getId(),
                otp
        );

        Instant expiresAt = now.plus(otpLifetime);

        PasswordResetRequest resetRequest =
                PasswordResetRequest.builder()
                        .user(user)
                        .otpHash(otpHash)
                        .otpExpiresAt(expiresAt)
                        .attemptCount(0)
                        .createdAt(now)
                        .build();

        resetRepo.save(resetRequest);

        eventPublisher.publishEvent(
                new PasswordResetEmailEvent(
                        user.getEmail(),
                        otp,
                        expiresAt,
                        otpLifetime.toSeconds()
                )
        );

        return forgotPasswordResponse();
    }


    // ==========================================
    // VERIFY OTP
    // ==========================================

    @Transactional(
            noRollbackFor = InvalidOtpException.class
    )
    public VerifyOtpResponse verifyOtp(
            VerifyOtpRequest request,
            HttpServletRequest servletRequest
    ) {

        checkVerifyOtpRateLimit(
                request.email(),
                servletRequest.getRemoteAddr()
        );

        User user = userRepo
                .findUserByEmailForUpdate(request.email())
                .orElseThrow(()-> new InvalidOtpException("Invalid email"));

        PasswordResetRequest resetRequest =
                resetRepo.findActiveRequest(user.getId())
                        .orElseThrow(()-> new InvalidOtpException("Invalid reset token"));

        Instant now = Instant.now();

        validateOtpRequest(resetRequest, now);

        boolean valid = otpService.verifyOtp(
                user.getId(),
                request.otp(),
                resetRequest.getOtpHash()
        );

        if (!valid) {

            recordFailedAttempt(resetRequest, now);

            throw new InvalidOtpException("Invalid otp");
        }

        String resetToken =
                otpService.generateResetToken();

        String resetTokenHash =
                otpService.hashResetToken(resetToken);

        resetRequest.setVerifiedAt(now);

        resetRequest.setResetTokenHash(resetTokenHash);

        resetRequest.setResetTokenExpiresAt(
                now.plus(resetTokenLifetime)
        );

        resetRepo.save(resetRequest);

        return new VerifyOtpResponse(
                "OTP verified successfully",
                resetToken,
                resetTokenLifetime.toSeconds()
        );
    }


    // ==========================================
    // RESET PASSWORD
    // ==========================================

    @Transactional
    public ApiResponse resetPassword(
            NewPasswordRequest request,
            HttpServletRequest servletRequest
    ) {

        String tokenHash = otpService.hashResetToken(
                request.resetToken()
        );

        checkResetPasswordRateLimit(
                tokenHash,
                servletRequest.getRemoteAddr()
        );

        validatePassword(request);

        Long userId = resetRepo
                .findUserIdByTokenHash(tokenHash)
                .orElseThrow(()-> new InvalidTokenException("Invalid token"));

        User user = userRepo
                .findByIdForUpdate(userId)
                .orElseThrow(this::invalidToken);

        PasswordResetRequest resetRequest =
                resetRepo.findByTokenHash(tokenHash)
                        .orElseThrow(this::invalidToken);

        Instant now = Instant.now();

        validateResetToken(resetRequest, now);

        String encodedPassword =
                passwordEncoder.encode(
                        request.newPassword()
                );

        // Update the existing user's password.
        user.setPassword(encodedPassword);

        userRepo.save(user);

        // Consume the reset token.
        resetRequest.setConsumedAt(Instant.now());

        resetRepo.save(resetRequest);

        // Invalidate any other recovery requests.
        resetRepo.revokeActiveRequests(
                user.getId(),
                Instant.now()
        );

        // Revoke all existing authentication sessions.
        refreshTokenService.logoutAll(
                user.getEmail()
        );

        return new ApiResponse(
                "Password reset successfully. "
                        + "Please sign in with your new password."
        );
    }


    // ==========================================
    // OTP VALIDATION
    // ==========================================

    private void validateOtpRequest(
            PasswordResetRequest request,
            Instant now
    ) {

        if (request.getRevokedAt() != null
                || request.getConsumedAt() != null
                || request.getVerifiedAt() != null
                || request.getAttemptCount() >= maxAttempts
                || !request.getOtpExpiresAt().isAfter(now)) {

            throw new InvalidOtpException("Invalid otp");
        }
    }

    private void recordFailedAttempt(
            PasswordResetRequest request,
            Instant now
    ) {

        int attempts = request.getAttemptCount() + 1;

        request.setAttemptCount(attempts);

        if (attempts >= maxAttempts) {
            request.setRevokedAt(now);
        }

        resetRepo.save(request);
    }

    private boolean isResendCooldownActive(
            Long userId,
            Instant now
    ) {

        return resetRepo.findLatestRequest(userId)
                .map(request ->
                        now.isBefore(
                                request.getCreatedAt()
                                        .plus(resendCooldown)
                        )
                )
                .orElse(false);
    }


    // ==========================================
    // RESET TOKEN VALIDATION
    // ==========================================

    private void validateResetToken(
            PasswordResetRequest request,
            Instant now
    ) {

        if (request.getRevokedAt() != null
                || request.getConsumedAt() != null
                || request.getVerifiedAt() == null
                || request.getResetTokenExpiresAt() == null
                || !request.getResetTokenExpiresAt()
                .isAfter(now)) {

            throw invalidToken();
        }
    }

    private InvalidTokenException invalidToken() {

        return new InvalidTokenException(
                "Invalid or expired password reset token"
        );
    }


    // ==========================================
    // PASSWORD VALIDATION
    // ==========================================

    private void validatePassword(
            NewPasswordRequest request
    ) {

        if (!request.newPassword()
                .equals(request.confirmPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match"
            );
        }
    }


    // ==========================================
    // RATE LIMITING
    // ==========================================

    private void checkForgotPasswordRateLimit(
            String email,
            String ip
    ) {

        rateLimitService.check(
                "forgot-password:ip:" + ip,
                10,
                3600
        );

        rateLimitService.check(
                "forgot-password:email:"
                        + email.toLowerCase(Locale.ROOT),
                3,
                900
        );
    }

    private void checkVerifyOtpRateLimit(
            String email,
            String ip
    ) {

        rateLimitService.check(
                "verify-otp:ip:" + ip,
                20,
                900
        );

        rateLimitService.check(
                "verify-otp:email:"
                        + email.toLowerCase(Locale.ROOT),
                10,
                900
        );
    }

    private void checkResetPasswordRateLimit(
            String tokenHash,
            String ip
    ) {

        rateLimitService.check(
                "reset-password:ip:" + ip,
                10,
                900
        );

        rateLimitService.check(
                "reset-password:token:" + tokenHash,
                5,
                900
        );
    }


    // ==========================================
    // COMMON RESPONSE
    // ==========================================

    private ApiResponse forgotPasswordResponse() {

        return new ApiResponse(
                "If an account exists with this email, "
                        + "a verification code will be sent."
        );
    }
}
