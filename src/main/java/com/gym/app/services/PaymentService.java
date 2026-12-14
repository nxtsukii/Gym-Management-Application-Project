package com.gym.app.services;

import com.gym.app.domain.Payment;
import com.gym.app.repository.PaymentRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class PaymentService {
    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = Objects.requireNonNull(
                paymentRepository, "Payment repository must not be null.");
    }

    public List<Payment> findAllPayments() throws SQLException {
        return paymentRepository.findAll();
    }

    public Optional<Payment> findByMembershipId(long membershipId) throws SQLException {
        return paymentRepository.findByMembershipId(membershipId);
    }
}
