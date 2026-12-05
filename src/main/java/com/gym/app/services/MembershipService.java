package com.gym.app.services;

import com.gym.app.domain.Membership;
import com.gym.app.repository.MembershipRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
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

    public List<Membership> findAllMemberships() throws SQLException {
        return membershipRepository.findAll();
    }

    public void setMembershipEnabled(long membershipId, boolean enabled)
            throws SQLException {
        if (membershipRepository.setEnabled(membershipId, enabled) == 0) {
            throw new IllegalStateException("Membership does not exist.");
        }
    }
}
