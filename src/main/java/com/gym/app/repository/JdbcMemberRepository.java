package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcMemberRepository implements MemberRepository {
    private static final String MEMBER_COLUMNS =
            "member_id, full_name, phone, email, joined_at";

    private final DatabaseConnection databaseConnection;

    public JdbcMemberRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public Member create(String fullName, String phone, String email) throws SQLException {
        String normalizedName = requireText(fullName, "Full name");
        String normalizedPhone = requireText(phone, "Phone");
        String sql = "INSERT INTO members (full_name, phone, email) VALUES (?, ?, ?)";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, normalizedName);
            statement.setString(2, normalizedPhone);
            statement.setString(3, email);
            statement.executeUpdate();

            long memberId;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating member did not return a generated ID.");
                }
                memberId = keys.getLong(1);
            }
            return findById(connection, memberId).orElseThrow(
                    () -> new SQLException("Created member could not be loaded."));
        }
    }

    @Override
    public List<Member> findAll() throws SQLException {
        String sql = "SELECT " + MEMBER_COLUMNS + " FROM members ORDER BY member_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Member> members = new ArrayList<>();
            while (results.next()) {
                members.add(mapMember(results));
            }
            return List.copyOf(members);
        }
    }

    @Override
    public Optional<Member> findById(long memberId) throws SQLException {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }

        try (Connection connection = databaseConnection.getConnection()) {
            return findById(connection, memberId);
        }
    }

    @Override
    public List<Member> searchByText(String searchText) throws SQLException {
        if (searchText == null || searchText.isBlank()) {
            throw new IllegalArgumentException("Search text must not be null or blank.");
        }

        String pattern = "%" + escapeLike(searchText.trim()) + "%";
        String sql = "SELECT " + MEMBER_COLUMNS
                + " FROM members"
                + " WHERE full_name LIKE ? ESCAPE '!'"
                + " OR phone LIKE ? ESCAPE '!'"
                + " OR email LIKE ? ESCAPE '!'"
                + " ORDER BY full_name, member_id";

        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);

            try (ResultSet results = statement.executeQuery()) {
                List<Member> members = new ArrayList<>();
                while (results.next()) {
                    members.add(mapMember(results));
                }
                return List.copyOf(members);
            }
        }
    }

    @Override
    public int updateProfile(Member member) throws SQLException {
        Objects.requireNonNull(member, "Member must not be null.");
        String sql = "UPDATE members"
                + " SET full_name = ?, phone = ?, email = ?"
                + " WHERE member_id = ?";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, member.fullName());
            statement.setString(2, member.phone());
            statement.setString(3, member.email());
            statement.setLong(4, member.memberId());
            return statement.executeUpdate();
        }
    }

    private static Optional<Member> findById(Connection connection, long memberId)
            throws SQLException {
        String sql = "SELECT " + MEMBER_COLUMNS
                + " FROM members WHERE member_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, memberId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        ? Optional.of(mapMember(results))
                        : Optional.empty();
            }
        }
    }

    private static Member mapMember(ResultSet results) throws SQLException {
        Timestamp joinedAt = results.getTimestamp("joined_at");
        if (joinedAt == null) {
            throw new SQLException("Member joined_at must not be null.");
        }
        return new Member(
                results.getLong("member_id"),
                results.getString("full_name"),
                results.getString("phone"),
                results.getString("email"),
                joinedAt.toLocalDateTime());
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}
