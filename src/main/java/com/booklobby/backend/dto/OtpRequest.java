package com.booklobby.backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class OtpRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Pattern(
            regexp = "^[a-zA-Z0-9._%+\\-]+@gmail\\.com$",
            message = "Only Gmail addresses are accepted (@gmail.com)"
    )
    private String email;

    private String otpCode;

    private String purpose = "VERIFY";
}