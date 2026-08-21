package com.booklobby.backend.service;

import java.util.List;
import com.booklobby.backend.dto.*;
import com.booklobby.backend.model.User;
import com.booklobby.backend.repository.UserRepository;
import com.booklobby.backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.booklobby.backend.exception.UserAlreadyExistsException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final OtpService otpService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("An account with this email already exists.");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("This username is already taken.");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .mobile(request.getMobile())
                .role(User.Role.MEMBER)
                .verified(Boolean.FALSE)
                .build();

        userRepository.save(user);

        return AuthResponse.builder()
                .email(user.getEmail())
                .username(user.getUsername())
                .message("Registration successful!")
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

        if (!Boolean.TRUE.equals(user.getVerified())) {
            throw new RuntimeException("Please verify your email before logging in.");
        }

        String jwtToken = jwtUtil.generateToken(user.getEmail());

        user.setCurrentToken(jwtToken);
        userRepository.save(user);
        // ───────────────────────

        return AuthResponse.builder()
                .token(jwtToken) // Pass the variable here
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole().name())
                .verified(true)
                .message("Login successful.")
                .build();
    }

    @Transactional
    public AuthResponse verifyOtp(String email, String code) {
        otpService.verifyOtp(email, code);

        // Direct SQL update
        userRepository.verifyUserByEmail(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found."));

        // ── STEP 3 ADDED HERE AS WELL ──
        // Because OTP acts as a login, we must track this token too!
        String jwtToken = jwtUtil.generateToken(email);
        user.setCurrentToken(jwtToken);
        userRepository.save(user);
        // ───────────────────────────────

        return AuthResponse.builder()
                .token(jwtToken) // Pass the variable here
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
                .verified(Boolean.TRUE.equals(user.getVerified()))
                .createdAt(user.getCreatedAt())
                .build();
    }

    public void deleteUnverifiedUser(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            if (!Boolean.TRUE.equals(user.getVerified())) {
                userRepository.delete(user);
            }
        });
    }

    public void updateUserRole(Long userId, String role) {
        // Validate role
        if (!role.equals("MEMBER") &&
                !role.equals("LIBRARIAN") &&
                !role.equals("ADMIN")) {
            throw new RuntimeException("Invalid role.");
        }
        userRepository.updateUserRole(userId, role);
    }

    public void resetPassword(ResetPasswordRequest request) {
        verifyOtp(request.getEmail(), request.getOtpCode());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public List<UserProfileResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        // 2. Pass it to the repository and extract just the content for this page
        return userRepository.findAll(pageable)
                .getContent()
                .stream()
                .map(user -> UserProfileResponse.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .mobile(user.getMobile())
                        .role(user.getRole().name())
                        .verified(Boolean.TRUE.equals(user.getVerified()))
                        .createdAt(user.getCreatedAt())
                        .build())
                .collect(java.util.stream.Collectors.toList());
    }
}