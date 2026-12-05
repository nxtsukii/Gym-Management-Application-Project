package com.gym.app.repository;

import com.gym.app.domain.Membership;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;

public interface MembershipRepository {
    Membership createWithPayment(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) throws SQLException;
}
