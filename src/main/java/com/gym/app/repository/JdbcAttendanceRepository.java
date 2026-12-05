package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Attendance;
import com.gym.app.domain.Membership;
import com.gym.app.services.CheckInPolicy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class JdbcAttendanceRepository implements AttendanceRepository {
    private final DatabaseConnection databaseConnection;

    public JdbcAttendanceRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public List<Attendance> findAll() throws SQLException {
        String sql = "SELECT attendance_id, membership_id, checkin_at"
                + " FROM attendance ORDER BY checkin_at DESC, attendance_id DESC";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Attendance> attendance = new ArrayList<>();
            while (results.next()) {
                Timestamp checkinAt = results.getTimestamp("checkin_at");
                if (checkinAt == null) {
                    throw new SQLException("Attendance check-in time must not be null.");
                }
                attendance.add(new Attendance(
                        results.getLong("attendance_id"),
                        results.getLong("membership_id"),
                        checkinAt.toLocalDateTime()));
            }
            return List.copyOf(attendance);
        }
    }

    @Override
    public Attendance checkIn(long membershipId, LocalDateTime checkinAt) throws SQLException {
        if (membershipId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }
        Objects.requireNonNull(checkinAt, "Check-in timestamp must not be null.");
        LocalDateTime recordedAt = checkinAt.withNano(0);

        try (Connection connection = databaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                long memberId = lockMembershipAndGetMemberId(connection, membershipId);
                lockMember(connection, memberId);

                List<Membership> memberships = findMemberships(connection, memberId);
                Membership membership = memberships.stream()
                        .filter(existing -> existing.membershipId() == membershipId)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Membership does not exist."));
                List<Attendance> sameDayAttendance =
                        findAttendanceForDate(connection, memberId, recordedAt.toLocalDate());
                CheckInPolicy.validateCheckIn(
                        membership, recordedAt, memberships, sameDayAttendance);

                long attendanceId = insertAttendance(
                        connection, membershipId, recordedAt);
                connection.commit();
                return new Attendance(attendanceId, membershipId, recordedAt);
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    private static long lockMembershipAndGetMemberId(
            Connection connection, long membershipId) throws SQLException {
        String sql = "SELECT member_id FROM memberships WHERE membership_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, membershipId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new IllegalArgumentException("Membership does not exist.");
                }
                return results.getLong("member_id");
            }
        }
    }

    private static void lockMember(Connection connection, long memberId) throws SQLException {
        String sql = "SELECT member_id FROM members WHERE member_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("Membership references a missing member.");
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
                    memberships.add(new Membership(
                            results.getLong("membership_id"),
                            results.getLong("member_id"),
                            results.getDate("start_date").toLocalDate(),
                            results.getDate("end_date").toLocalDate(),
                            results.getBigDecimal("fee"),
                            results.getBoolean("is_enabled")));
                }
                return memberships;
            }
        }
    }

    private static List<Attendance> findAttendanceForDate(
            Connection connection, long memberId, LocalDate date) throws SQLException {
        String sql = "SELECT a.attendance_id, a.membership_id, a.checkin_at"
                + " FROM attendance a"
                + " JOIN memberships m ON m.membership_id = a.membership_id"
                + " WHERE m.member_id = ? AND a.checkin_at >= ? AND a.checkin_at < ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            statement.setObject(2, date.atStartOfDay());
            statement.setObject(3, date.plusDays(1).atStartOfDay());
            try (ResultSet results = statement.executeQuery()) {
                List<Attendance> attendance = new ArrayList<>();
                while (results.next()) {
                    Timestamp checkinAt = results.getTimestamp("checkin_at");
                    if (checkinAt == null) {
                        throw new SQLException("Attendance check-in time must not be null.");
                    }
                    attendance.add(new Attendance(
                            results.getLong("attendance_id"),
                            results.getLong("membership_id"),
                            checkinAt.toLocalDateTime()));
                }
                return attendance;
            }
        }
    }

    private static long insertAttendance(
            Connection connection, long membershipId, LocalDateTime checkinAt)
            throws SQLException {
        String sql = "INSERT INTO attendance (membership_id, checkin_at) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, membershipId);
            statement.setObject(2, checkinAt);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Check-in did not return a generated ID.");
                }
                return keys.getLong(1);
            }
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
