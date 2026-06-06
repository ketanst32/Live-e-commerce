package com.liveshop.dto;

import com.liveshop.entity.Streamer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class StreamerDtos {
    private StreamerDtos() {}

    /** Admin creates a streamer = a new USER-credentialed account + streamer profile. */
    public record CreateStreamerRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6) String password,
            @NotBlank String fullName,
            @NotBlank String displayName,
            String bio,
            String avatarUrl,
            Boolean approved
    ) {}

    public record StreamerResponse(
            Long id,
            Long userId,
            String email,
            String fullName,
            String displayName,
            String bio,
            String avatarUrl,
            boolean approved
    ) {
        public static StreamerResponse from(Streamer s) {
            return new StreamerResponse(
                    s.getId(), s.getUser().getId(), s.getUser().getEmail(),
                    s.getUser().getFullName(), s.getDisplayName(), s.getBio(),
                    s.getAvatarUrl(), s.isApproved());
        }
    }
}
