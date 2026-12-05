package com.gym.app.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record PaymentRecord(
        int paymentId,
        int membershipId,
        BigDecimal amount,
        LocalDateTime paidAt) {

    public PaymentRecord {
        if (paymentId <= 0) {
            throw new IllegalArgumentException("Payment ID must be positive.");
        }
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        amount = Objects.requireNonNull(amount, "Payment amount must not be null.");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Payment amount must be non-negative.");
        }
        BigDecimal normalizedAmount = amount.stripTrailingZeros();
        if (normalizedAmount.scale() > 0) {
            throw new IllegalArgumentException("Payment amount must be a whole number.");
        }
        if (normalizedAmount.precision() - normalizedAmount.scale() > 12) {
            throw new IllegalArgumentException("Payment amount must not exceed DECIMAL(12,0).");
        }
        paidAt = Objects.requireNonNull(paidAt, "Payment timestamp must not be null.");
    }
}
