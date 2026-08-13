package com.example.AI_mock_interviewer.controller;

import com.example.AI_mock_interviewer.dto.request.*;
import com.example.AI_mock_interviewer.dto.ApiResponse;
import com.example.AI_mock_interviewer.dto.response.AuthUserProjectionResponse;
import com.example.AI_mock_interviewer.dto.response.AuthenticationResponse;
import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import com.example.AI_mock_interviewer.service.AuthenticationService;
import com.nimbusds.jose.JOSEException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {
    AuthenticationService authenticationService;

    @PostMapping("/login")
    public ApiResponse<AuthenticationResponse> login(
            @RequestBody AuthenticationRequest request
    ) {
        var authResult = authenticationService.authenticate(request);

        return ApiResponse.<AuthenticationResponse>builder()
                .result(authResult)
                .code(200)
                .message("Login successful")
                .build();
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }

        String token = authHeader.substring(7);
        authenticationService.logout(new LogoutRequest(token));

        return ApiResponse.<Void>builder()
                .code(200)
                .message("Đăng xuất thành công")
                .build();
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthenticationResponse> refreshToken(
            @RequestBody RefreshRequest request
    ) throws ParseException, JOSEException {

        var authResult = authenticationService.refreshToken(request);

        return ApiResponse.<AuthenticationResponse>builder()
                .code(200)
                .result(authResult)
                .message("Làm mới token thành công")
                .build();
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@RequestBody RegisterRequest request) {
        authenticationService.register(request);

        return ApiResponse.<Void>builder()
                .code(200)
                .message("Đăng ký thành công")
                .build();
    }

    // Reset password → tạo temp password
    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        authenticationService.sendResetPasswordOtp(request);

        return ApiResponse.<Void>builder()
                .code(200)
                .message("Mật khẩu tạm đã được tạo")
                .build();
    }

    @PostMapping("/change-forgot")
    public ApiResponse<Void> changeForgotPassword(@RequestBody ResetPasswordRequest request) {
        authenticationService.resetPasswordWithTempPassword(request);

        return ApiResponse.<Void>builder()
                .code(200)
                .message("Mật khẩu đã được đổi")
                .build();
    }

    // User đã login -> đổi mật khẩu chính
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(
            @RequestBody ChangePasswordRequest request
    ) {
        // authentication.getName() = providerUserId (email)
        String providerUserId = SecurityContextHolder.getContext().getAuthentication().getName();

        authenticationService.changePassword(providerUserId, request);

        return ApiResponse.<Void>builder()
                .code(200)
                .message("Đổi mật khẩu thành công")
                .build();
    }

    @PostMapping("/verify")
    public ApiResponse<AuthenticationResponse> verifyAccount(@RequestBody VerifyOtpRequest request) {
        return ApiResponse.<AuthenticationResponse>builder()
                .code(200)
                .result(authenticationService.verifyRegistration(request))
                .build();
    }

    @PostMapping("/resend-verification")
    public ApiResponse<Void> resendVerification(@RequestParam String email) {
        authenticationService.resendRegistrationOtp(email);
        return ApiResponse.<Void>builder()
                .code(200)
                .message("OTP đã được gửi đến email của bạn")
                .build();
    }

    @GetMapping("/me")
    public ApiResponse<AuthUserProjectionResponse> getMyProfile() {
        String providerUserId = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        var profile = authenticationService.getMyProfile(providerUserId);

        return ApiResponse.<AuthUserProjectionResponse>builder()
                .code(200)
                .result(profile)
                .build();
    }
}
