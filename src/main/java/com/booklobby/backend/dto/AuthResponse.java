package com.booklobby.backend.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthResponse {

    private String token;
    private String username;
    private String email;
    private String role;
    private boolean verified;
    private String message;

    public AuthResponse(String message) {
        this.message = message;
    }
}