package com.gym.app.repository;

import com.gym.app.domain.Payment;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository {
    List<Payment> findAll() throws SQLException;

    Optional<Payment> findByMembershipId(long membershipId) throws SQLException;
}
