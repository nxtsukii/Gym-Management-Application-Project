package com.gym.app.domain;

import java.time.LocalDateTime;
import java.util.Objects;

public record Attendance(
        long attendanceId,
        long membershipId,
        LocalDateTime checkinAt) {

    public Attendance {
        if (attendanceId <= 0) {
            throw new IllegalArgumentException("Attendance ID must be positive.");
        }
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        checkinAt = Objects.requireNonNull(checkinAt, "Check-in timestamp must not be null.");
    }
}
