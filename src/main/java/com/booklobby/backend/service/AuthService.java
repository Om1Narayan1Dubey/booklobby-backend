package com.booklobby.backend.service;

import com.booklobby.backend.dto.*;
import com.booklobby.backend.model.User;
import com.booklobby.backend.repository.UserRepository;
import com.booklobby.backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final OtpService otpService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("An account with this email already exists.");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("This username is already taken.");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .mobile(request.getMobile())
                .role(User.Role.MEMBER)
                .isVerified(false)
                .build();

        userRepository.save(user);
        otpService.sendOtp(user.getEmail());

        return AuthResponse.builder()
                .email(user.getEmail())
                .username(user.getUsername())
                .message("Registration successful! A verification code has been sent to "
                        + user.getEmail())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException("No account found with this email.")
                );

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Incorrect password. Please try again.");
        }

        if (!user.isVerified()) {
            throw new RuntimeException("Please verify your email before logging in.");
        }

        return AuthResponse.builder()
                .token(jwtUtil.generateToken(user.getEmail()))
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole().name())
                .verified(true)
                .message("Login successful.")
                .build();
    }

    public AuthResponse verifyOtp(String email, String code) {
        otpService.verifyOtp(email, code);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found."));

        user.setVerified(true);
        userRepository.save(user);

        return AuthResponse.builder()
                .token(jwtUtil.generateToken(email))
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole().name())
                .verified(true)
                .message("Email verified. You are now logged in.")
                .build();
    }

    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found."));

        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .mobile(user.getMobile())
                .role(user.getRole().name())
                .verified(user.isVerified())
                .createdAt(user.getCreatedAt())
                .build();
    }
}