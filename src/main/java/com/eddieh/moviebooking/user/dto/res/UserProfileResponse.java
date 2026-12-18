package com.eddieh.moviebooking.user.dto.res;

import com.eddieh.moviebooking.user.entity.Role;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        Instant createdAt
) {
}
