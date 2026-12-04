package com.gym.app.services;

import com.gym.app.domain.Membership;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;

public final class MembershipPolicy {
    private MembershipPolicy() {
    }

    public static void validateNoOverlap(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            Collection<Membership> existingMemberships) {
        Objects.requireNonNull(existingMemberships, "Existing memberships must not be null.");

        Membership candidate = new Membership(
                1,
                memberId,
                startDate,
                endDate,
                java.math.BigDecimal.ZERO,
                true);

        for (Membership existing : existingMemberships) {
            if (candidate.overlaps(existing)) {
                throw new IllegalArgumentException(
                        "Membership date range overlaps an existing membership.");
            }
        }
    }
}
