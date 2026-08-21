package com.booklobby.backend.controller;

import com.booklobby.backend.dto.*;
import com.booklobby.backend.service.AuthService;
import com.booklobby.backend.service.OtpService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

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

    // POST /api/auth/reset-password
    @PostMapping("/reset-password")
    public ResponseEntity<AuthResponse> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        authService.resetPassword(request);

        return ResponseEntity.ok(new AuthResponse("Password reset successfully."));
    }

    // POST /api/auth/login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    // POST /api/auth/send-otp
    @PostMapping("/send-otp")
    public ResponseEntity<AuthResponse> sendOtp(@Valid @RequestBody OtpRequest request) {
        otpService.sendOtp(request.getEmail(), request.getPurpose());
        return ResponseEntity.ok(new AuthResponse("OTP sent to " + request.getEmail()));
    }

    // POST /api/auth/verify-otp
    @PostMapping("/verify-otp")
    public ResponseEntity<AuthResponse> verifyOtp(
            @RequestBody OtpRequest request) {
        return ResponseEntity.ok(
                authService.verifyOtp(request.getEmail(), request.getOtpCode())
        );
    }

    // GET /api/auth/me
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getProfile(
            Authentication authentication) {
        String email = (String) authentication.getPrincipal();
        return ResponseEntity.ok(authService.getProfile(email));
    }

    // DELETE /api/auth/delete-unverified
    @DeleteMapping("/delete-unverified")
    public ResponseEntity<AuthResponse> deleteUnverifiedUser(
            @RequestBody OtpRequest request) {
        authService.deleteUnverifiedUser(request.getEmail());
        return ResponseEntity.ok(new AuthResponse("User removed."));
    }

    // GET /api/auth/users - Admin only
    @GetMapping("/users")
    public ResponseEntity<List<UserProfileResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        // Now we pass the page and size arguments directly into the service!
        return ResponseEntity.ok(authService.getAllUsers(page, size));
    }

    // PUT /api/auth/users/{id}/role — Admin only
    @PutMapping("/users/{id}/role")
    public ResponseEntity<AuthResponse> updateRole(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        authService.updateUserRole(id, body.get("role"));
        return ResponseEntity.ok(new AuthResponse("Role updated successfully."));
    }
}