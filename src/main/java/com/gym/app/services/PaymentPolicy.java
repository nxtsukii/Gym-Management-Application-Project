package com.gym.app.services;

import com.gym.app.domain.Membership;
import com.gym.app.domain.Payment;
import java.util.Collection;
import java.util.Objects;

public final class PaymentPolicy {
    private PaymentPolicy() {
    }

    public static void validatePayment(
            Membership membership,
            Payment payment,
            Collection<Payment> existingPayments) {
        Objects.requireNonNull(membership, "Membership must not be null.");
        Objects.requireNonNull(payment, "Payment must not be null.");
        Objects.requireNonNull(existingPayments, "Existing payments must not be null.");

        if (payment.membershipId() != membership.membershipId()) {
            throw new IllegalArgumentException(
                    "Payment membership must match the target membership.");
        }
        if (payment.amount().compareTo(membership.fee()) != 0) {
            throw new IllegalArgumentException(
                    "Payment amount must equal the membership fee.");
        }
        boolean alreadyPaid = existingPayments.stream()
                .anyMatch(existing -> existing.membershipId() == membership.membershipId());
        if (alreadyPaid) {
            throw new IllegalStateException(
                    "Membership already has a payment.");
        }
    }
}
