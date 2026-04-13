package com.booklobby.backend.controller;

import com.booklobby.backend.dto.*;
import com.booklobby.backend.service.AuthService;
import com.booklobby.backend.service.OtpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final OtpService  otpService;

    // POST /api/auth/register
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    // POST /api/auth/send-otp
    @PostMapping("/send-otp")
    public ResponseEntity<AuthResponse> sendOtp(
            @Valid @RequestBody OtpRequest request) {
        otpService.sendOtp(request.getEmail());
        return ResponseEntity.ok(
                new AuthResponse("OTP sent to " + request.getEmail())
        );
    }

    // POST /api/auth/verify-otp
    @PostMapping("/verify-otp")
    public ResponseEntity<AuthResponse> verifyOtp(
            @RequestBody OtpRequest request) {
        return ResponseEntity.ok(
                authService.verifyOtp(request.getEmail(), request.getOtpCode())
        );
    }

    // GET /api/auth/me  — requires Authorization: Bearer <token>
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getProfile(
            Authentication authentication) {
        String email = (String) authentication.getPrincipal();
        return ResponseEntity.ok(authService.getProfile(email));
    }
}