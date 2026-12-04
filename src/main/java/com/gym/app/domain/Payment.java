package com.gym.app.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record Payment(
        long paymentId,
        long membershipId,
        BigDecimal amount,
        LocalDateTime paidAt) {

    public Payment {
        if (paymentId <= 0) {
            throw new IllegalArgumentException("Payment ID must be positive.");
        }
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        amount = Objects.requireNonNull(amount, "Payment amount must not be null.");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Payment amount must not be negative.");
        }
        paidAt = Objects.requireNonNull(paidAt, "Payment timestamp must not be null.");
    }
}
