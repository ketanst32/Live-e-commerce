package com.liveshop.dto;

import com.liveshop.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Authentication-related request/response payloads. */
public final class AuthDtos {
    private AuthDtos() {}

    /** Public self-registration always creates a USER. Admin/streamer accounts are created by an admin. */
    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName
    ) {}

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            String email,
            String fullName,
            Role role,
            Long streamerId   // populated only for STREAMER accounts
    ) {}
}
