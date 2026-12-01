package com.gym.app.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record Membership(
        long membershipId,
        long memberId,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal fee,
        boolean enabled) {

    public Membership {
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        if (memberId <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }
        startDate = Objects.requireNonNull(startDate, "Start date must not be null.");
        endDate = Objects.requireNonNull(endDate, "End date must not be null.");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date.");
        }
        fee = Objects.requireNonNull(fee, "Membership fee must not be null.");
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("Membership fee must not be negative.");
        }
    }

    public boolean isActiveOn(LocalDate date) {
        Objects.requireNonNull(date, "Date must not be null.");
        return enabled && !date.isBefore(startDate) && !date.isAfter(endDate);
    }

}
