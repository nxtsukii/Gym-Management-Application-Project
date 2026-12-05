package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Payment;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcPaymentRepository implements PaymentRepository {
    private static final String PAYMENT_COLUMNS =
            "payment_id, membership_id, amount, paid_at";

    private final DatabaseConnection databaseConnection;

    public JdbcPaymentRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public List<Payment> findAll() throws SQLException {
        String sql = "SELECT " + PAYMENT_COLUMNS + " FROM payments ORDER BY payment_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Payment> payments = new ArrayList<>();
            while (results.next()) {
                payments.add(mapPayment(results));
            }
            return List.copyOf(payments);
        }
    }

    @Override
    public Optional<Payment> findByMembershipId(long membershipId) throws SQLException {
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        String sql = "SELECT " + PAYMENT_COLUMNS
                + " FROM payments WHERE membership_id = ?";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, membershipId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        ? Optional.of(mapPayment(results))
                        : Optional.empty();
            }
        }
    }

    private static Payment mapPayment(ResultSet results) throws SQLException {
        Timestamp paidAt = results.getTimestamp("paid_at");
        if (paidAt == null) {
            throw new SQLException("Payment paid_at must not be null.");
        }
        return new Payment(
                results.getLong("payment_id"),
                results.getLong("membership_id"),
                results.getBigDecimal("amount"),
                paidAt.toLocalDateTime());
    }
}
