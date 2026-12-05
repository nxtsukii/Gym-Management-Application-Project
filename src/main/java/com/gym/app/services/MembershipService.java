package com.gym.app.services;

import com.gym.app.domain.Membership;
import com.gym.app.repository.MembershipRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;

public final class MembershipService {
    private final MembershipRepository membershipRepository;

    public MembershipService(MembershipRepository membershipRepository) {
        this.membershipRepository = Objects.requireNonNull(
                membershipRepository, "Membership repository must not be null.");
    }

    public Membership createMembershipWithPayment(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) throws SQLException {
        return membershipRepository.createWithPayment(
                memberId, startDate, endDate, fee);
    }
}
