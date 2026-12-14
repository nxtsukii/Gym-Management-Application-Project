package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Personnel;
import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import com.gym.app.domain.PersonnelDraft;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcPersonnelRepository implements PersonnelRepository {
    private static final String PERSONNEL_COLUMNS =
            "personnel_id, full_name, phone, email, personnel_type, personnel_status,"
                    + " staff_shift, trainer_specialty";

    private final DatabaseConnection databaseConnection;

    public JdbcPersonnelRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public Personnel create(PersonnelDraft draft) throws SQLException {
        Objects.requireNonNull(draft, "Personnel draft must not be null.");
        String sql = "INSERT INTO personnel"
                + " (full_name, phone, email, personnel_type, personnel_status,"
                + " staff_shift, trainer_specialty)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            bindDraft(statement, draft);
            statement.executeUpdate();

            long personnelId;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating personnel did not return a generated ID.");
                }
                personnelId = keys.getLong(1);
            }
            return findById(connection, personnelId).orElseThrow(
                    () -> new SQLException("Created personnel could not be loaded."));
        }
    }

    @Override
    public List<Personnel> findAll() throws SQLException {
        String sql = "SELECT " + PERSONNEL_COLUMNS + " FROM personnel"
                + " ORDER BY full_name, personnel_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Personnel> personnel = new ArrayList<>();
            while (results.next()) {
                personnel.add(mapPersonnel(results));
            }
            return List.copyOf(personnel);
        }
    }

    @Override
    public Optional<Personnel> findById(long personnelId) throws SQLException {
        requirePositiveId(personnelId);
        try (Connection connection = databaseConnection.getConnection()) {
            return findById(connection, personnelId);
        }
    }

    @Override
    public int update(Personnel personnel) throws SQLException {
        Objects.requireNonNull(personnel, "Personnel must not be null.");
        String sql = "UPDATE personnel SET full_name = ?, phone = ?, email = ?,"
                + " personnel_type = ?, personnel_status = ?, staff_shift = ?,"
                + " trainer_specialty = ? WHERE personnel_id = ?";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, personnel.fullName());
            statement.setString(2, personnel.phone());
            statement.setString(3, personnel.email());
            statement.setString(4, personnel.personnelType().name());
            statement.setString(5, personnel.status().name());
            statement.setString(6, personnel.staffShift());
            statement.setString(7, personnel.trainerSpecialty());
            statement.setLong(8, personnel.personnelId());
            return statement.executeUpdate();
        }
    }

    @Override
    public int deleteById(long personnelId) throws SQLException {
        requirePositiveId(personnelId);
        String sql = "DELETE FROM personnel WHERE personnel_id = ?";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, personnelId);
            return statement.executeUpdate();
        }
    }

    private static Optional<Personnel> findById(Connection connection, long personnelId)
            throws SQLException {
        String sql = "SELECT " + PERSONNEL_COLUMNS + " FROM personnel WHERE personnel_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, personnelId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        ? Optional.of(mapPersonnel(results))
                        : Optional.empty();
            }
        }
    }

    private static void bindDraft(PreparedStatement statement, PersonnelDraft draft)
            throws SQLException {
        statement.setString(1, draft.fullName());
        statement.setString(2, draft.phone());
        statement.setString(3, draft.email());
        statement.setString(4, draft.personnelType().name());
        statement.setString(5, draft.status().name());
        statement.setString(6, draft.staffShift());
        statement.setString(7, draft.trainerSpecialty());
    }

    private static Personnel mapPersonnel(ResultSet results) throws SQLException {
        return new Personnel(
                results.getLong("personnel_id"),
                results.getString("full_name"),
                results.getString("phone"),
                results.getString("email"),
                PersonnelType.valueOf(results.getString("personnel_type")),
                PersonnelStatus.valueOf(results.getString("personnel_status")),
                results.getString("staff_shift"),
                results.getString("trainer_specialty"));
    }

    private static void requirePositiveId(long personnelId) {
        if (personnelId <= 0) {
            throw new IllegalArgumentException("Personnel ID must be positive.");
        }
    }
}
