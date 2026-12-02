package com.gym.app.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class MembershipTest {
    private static final LocalDate START_DATE = LocalDate.of(2026, 12, 1);
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 31);

    @Test
    void isActiveOnIncludesStartAndEndDates() {
        Membership membership = membership(true);

        assertTrue(membership.isActiveOn(START_DATE));
        assertTrue(membership.isActiveOn(END_DATE));
    }

    @Test
    void isInactiveOutsideDateRange() {
        Membership membership = membership(true);

        assertFalse(membership.isActiveOn(START_DATE.minusDays(1)));
        assertFalse(membership.isActiveOn(END_DATE.plusDays(1)));
    }

    @Test
    void disabledMembershipIsInactiveWithinDateRange() {
        assertFalse(membership(false).isActiveOn(START_DATE));
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        assertThrows(IllegalArgumentException.class, () -> new Membership(
                1,
                1,
                END_DATE,
                START_DATE,
                BigDecimal.ZERO,
                true));
    }

    @Test
    void reportsDerivedMembershipStatus() {
        Membership membership = membership(true);

        assertEquals(Membership.Status.ACTIVE, membership.statusOn(START_DATE));
        assertEquals(Membership.Status.EXPIRED, membership.statusOn(END_DATE.plusDays(1)));
        assertEquals(Membership.Status.INACTIVE, membership.statusOn(START_DATE.minusDays(1)));
        assertEquals(Membership.Status.INACTIVE, membership(false).statusOn(START_DATE));
    }

    private static Membership membership(boolean enabled) {
        return new Membership(
                1,
                1,
                START_DATE,
                END_DATE,
                new BigDecimal("100.00"),
                enabled);
    }
}
