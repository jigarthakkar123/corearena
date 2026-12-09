package com.codearena.dto;

import com.codearena.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            String fullName
    ) {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record UserSummary(
            Long id,
            String username,
            String email,
            String fullName,
            Role role,
            long solvedCount,
            long totalSubmissions,
            long acceptedSubmissions
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}
}
