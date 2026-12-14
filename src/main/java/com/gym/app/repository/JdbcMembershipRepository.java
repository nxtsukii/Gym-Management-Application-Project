package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Membership;
import com.gym.app.services.MembershipPolicy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class JdbcMembershipRepository implements MembershipRepository {
    private final DatabaseConnection databaseConnection;

    public JdbcMembershipRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public List<Membership> findAll() throws SQLException {
        String sql = "SELECT membership_id, member_id, start_date, end_date, fee, is_enabled"
                + " FROM memberships ORDER BY membership_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Membership> memberships = new ArrayList<>();
            while (results.next()) {
                memberships.add(mapMembership(results));
            }
            return List.copyOf(memberships);
        }
    }

    @Override
    public int setEnabled(long membershipId, boolean enabled) throws SQLException {
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        String sql = "UPDATE memberships SET is_enabled = ? WHERE membership_id = ?";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, enabled);
            statement.setLong(2, membershipId);
            return statement.executeUpdate();
        }
    }

    @Override
    public Membership createWithPayment(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) throws SQLException {
        validateInput(memberId, startDate, endDate, fee);
        BigDecimal normalizedFee = fee.setScale(0);

        try (Connection connection = databaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockMember(connection, memberId);
                MembershipPolicy.validateNoOverlap(
                        memberId, startDate, endDate, findMemberships(connection, memberId));

                long membershipId = insertMembership(
                        connection, memberId, startDate, endDate, normalizedFee);
                insertPayment(connection, membershipId, normalizedFee);
                connection.commit();

                return new Membership(
                        membershipId, memberId, startDate, endDate, normalizedFee, true);
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    private static void validateInput(
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }
        Objects.requireNonNull(startDate, "Start date must not be null.");
        Objects.requireNonNull(endDate, "End date must not be null.");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date.");
        }
        Objects.requireNonNull(fee, "Membership fee must not be null.");
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("Membership fee must not be negative.");
        }
        if (fee.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException(
                    "Membership fee must be a whole amount.");
        }
    }

    private static void lockMember(Connection connection, long memberId) throws SQLException {
        String sql = "SELECT member_id FROM members WHERE member_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new IllegalArgumentException("Member does not exist.");
                }
            }
        }
    }

    private static List<Membership> findMemberships(Connection connection, long memberId)
            throws SQLException {
        String sql = "SELECT membership_id, member_id, start_date, end_date, fee, is_enabled"
                + " FROM memberships WHERE member_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                List<Membership> memberships = new ArrayList<>();
                while (results.next()) {
                    memberships.add(mapMembership(results));
                }
                return memberships;
            }
        }
    }

    private static Membership mapMembership(ResultSet results) throws SQLException {
        return new Membership(
                results.getLong("membership_id"),
                results.getLong("member_id"),
                results.getDate("start_date").toLocalDate(),
                results.getDate("end_date").toLocalDate(),
                results.getBigDecimal("fee"),
                results.getBoolean("is_enabled"));
    }

    private static long insertMembership(
            Connection connection,
            long memberId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal fee) throws SQLException {
        String sql = "INSERT INTO memberships"
                + " (member_id, start_date, end_date, fee, is_enabled)"
                + " VALUES (?, ?, ?, ?, TRUE)";
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, memberId);
            statement.setObject(2, startDate);
            statement.setObject(3, endDate);
            statement.setBigDecimal(4, fee);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating membership did not return a generated ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    private static void insertPayment(
            Connection connection, long membershipId, BigDecimal fee) throws SQLException {
        String sql = "INSERT INTO payments (membership_id, amount) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, membershipId);
            statement.setBigDecimal(2, fee);
            statement.executeUpdate();
        }
    }

    private static void rollback(Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
