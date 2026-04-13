package com.booklobby.backend.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserProfileResponse {

    private Long id;
    private String username;
    private String email;
    private String mobile;
    private String role;
    private boolean verified;
    private LocalDateTime createdAt;
}