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

    public enum Status {
        ACTIVE,
        EXPIRED,
        INACTIVE
    }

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

    public Status statusOn(LocalDate date) {
        Objects.requireNonNull(date, "Date must not be null.");
        if (!enabled || date.isBefore(startDate)) {
            return Status.INACTIVE;
        }
        if (date.isAfter(endDate)) {
            return Status.EXPIRED;
        }
        return Status.ACTIVE;
    }

    public boolean overlaps(Membership other) {
        Objects.requireNonNull(other, "Other membership must not be null.");
        if (memberId != other.memberId()) {
            return false;
        }
        return !endDate.isBefore(other.startDate())
                && !other.endDate().isBefore(startDate);
    }

}
