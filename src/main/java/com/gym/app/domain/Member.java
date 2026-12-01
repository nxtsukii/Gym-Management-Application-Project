package com.gym.app.domain;

import java.time.LocalDateTime;
import java.util.Objects;

public record Member(
        long memberId,
        String fullName,
        String phone,
        String email,
        LocalDateTime joinedAt) {

    public Member {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }
        fullName = requireText(fullName, "Full name");
        phone = requireText(phone, "Phone");
        joinedAt = Objects.requireNonNull(joinedAt, "Join date must not be null.");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
