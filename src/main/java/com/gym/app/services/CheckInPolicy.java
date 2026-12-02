package com.gym.app.services;

import com.gym.app.domain.Attendance;
import com.gym.app.domain.Membership;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

public final class CheckInPolicy {
    private CheckInPolicy() {
    }

    public static void validateCheckIn(
            Membership membership,
            LocalDateTime checkinAt,
            Collection<Membership> memberMemberships,
            Collection<Attendance> attendanceRecords) {
        Objects.requireNonNull(membership, "Membership must not be null.");
        Objects.requireNonNull(checkinAt, "Check-in timestamp must not be null.");
        Objects.requireNonNull(memberMemberships, "Member memberships must not be null.");
        Objects.requireNonNull(attendanceRecords, "Attendance records must not be null.");

        if (!membership.isActiveOn(checkinAt.toLocalDate())) {
            throw new IllegalStateException(
                    "Check-in requires an active enabled membership.");
        }

        LocalDate checkinDate = checkinAt.toLocalDate();
        for (Attendance attendance : attendanceRecords) {
            boolean belongsToMember = memberMemberships.stream()
                    .anyMatch(existing -> existing.membershipId()
                            == attendance.membershipId());
            if (belongsToMember
                    && attendance.checkinAt().toLocalDate().equals(checkinDate)) {
                throw new IllegalStateException(
                        "Member already has a successful check-in for this day.");
            }
        }
    }
}
