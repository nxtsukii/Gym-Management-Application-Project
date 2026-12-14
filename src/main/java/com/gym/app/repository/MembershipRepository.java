package com.gym.app.repository;

import com.gym.app.domain.Membership;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface MembershipRepository {
    List<Membership> findAll() throws SQLException;

    int setEnabled(long membershipId, boolean enabled) throws SQLException;

    Membership createWithPayment(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) throws SQLException;
}
