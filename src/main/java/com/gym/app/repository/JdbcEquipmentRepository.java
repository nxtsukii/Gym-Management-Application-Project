package com.gym.app.repository;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.Equipment;
import com.gym.app.domain.Equipment.MaintenanceStatus;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.EquipmentMaintenanceRecord;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcEquipmentRepository implements EquipmentRepository {
    private static final String EQUIPMENT_SELECT =
            "SELECT e.equipment_id, e.equipment_name, e.equipment_category, e.location,"
                    + " e.registered_on, e.purchase_date, e.general_notes,"
                    + " e.maintenance_required, e.maintenance_interval_months,"
                    + " e.next_maintenance_date, e.maintenance_status, e.is_retired,"
                    + " (SELECT MAX(h.completed_on) FROM equipment_maintenance_history h"
                    + " WHERE h.equipment_id = e.equipment_id) AS last_maintenance_date"
                    + " FROM equipment e";

    private final DatabaseConnection databaseConnection;

    public JdbcEquipmentRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(
                databaseConnection, "Database connection provider must not be null.");
    }

    @Override
    public Equipment create(EquipmentDraft draft, LocalDate registeredOn) throws SQLException {
        Objects.requireNonNull(draft, "Equipment draft must not be null.");
        Objects.requireNonNull(registeredOn, "Registration date must not be null.");

        LocalDate purchaseDate = draft.purchaseDate() == null
                ? registeredOn
                : draft.purchaseDate();
        LocalDate nextMaintenanceDate = draft.maintenanceRequired()
                ? registeredOn.plusMonths(draft.maintenanceIntervalMonths())
                : null;
        String sql = "INSERT INTO equipment (equipment_name, equipment_category, location,"
                + " registered_on, purchase_date, general_notes, maintenance_required,"
                + " maintenance_interval_months, next_maintenance_date, maintenance_status)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'OPERATING')";

        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, draft.equipmentName());
            statement.setString(2, draft.category());
            statement.setString(3, draft.location());
            statement.setDate(4, Date.valueOf(registeredOn));
            statement.setDate(5, Date.valueOf(purchaseDate));
            statement.setString(6, draft.generalNotes());
            statement.setBoolean(7, draft.maintenanceRequired());
            setNullableInteger(statement, 8, draft.maintenanceIntervalMonths());
            setNullableDate(statement, 9, nextMaintenanceDate);
            statement.executeUpdate();

            long equipmentId;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating equipment did not return a generated ID.");
                }
                equipmentId = keys.getLong(1);
            }
            return findById(connection, equipmentId).orElseThrow(
                    () -> new SQLException("Created equipment could not be loaded."));
        }
    }

    @Override
    public List<Equipment> findAllActive() throws SQLException {
        String sql = EQUIPMENT_SELECT + " WHERE e.is_retired = FALSE"
                + " ORDER BY e.equipment_name, e.equipment_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<Equipment> equipment = new ArrayList<>();
            while (results.next()) {
                equipment.add(mapEquipment(results));
            }
            return List.copyOf(equipment);
        }
    }

    @Override
    public Optional<Equipment> findById(long equipmentId) throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        try (Connection connection = databaseConnection.getConnection()) {
            return findById(connection, equipmentId);
        }
    }

    @Override
    public List<Equipment> findMaintenanceAlerts(LocalDate today, int warningDays)
            throws SQLException {
        Objects.requireNonNull(today, "Alert date must not be null.");
        if (warningDays < 0) {
            throw new IllegalArgumentException("Warning days must not be negative.");
        }

        String sql = EQUIPMENT_SELECT
                + " WHERE e.is_retired = FALSE"
                + " AND e.maintenance_required = TRUE"
                + " AND (e.next_maintenance_date <= ?"
                + " OR e.maintenance_status = 'UNDER_MAINTENANCE')"
                + " ORDER BY e.next_maintenance_date, e.equipment_id";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(today.plusDays(warningDays)));
            try (ResultSet results = statement.executeQuery()) {
                List<Equipment> equipment = new ArrayList<>();
                while (results.next()) {
                    equipment.add(mapEquipment(results));
                }
                return List.copyOf(equipment);
            }
        }
    }

    @Override
    public int update(Equipment equipment) throws SQLException {
        Objects.requireNonNull(equipment, "Equipment must not be null.");
        String sql = "UPDATE equipment SET equipment_name = ?, equipment_category = ?,"
                + " location = ?, purchase_date = ?, general_notes = ?,"
                + " maintenance_required = ?, maintenance_interval_months = ?,"
                + " next_maintenance_date = ?, maintenance_status = ?"
                + " WHERE equipment_id = ? AND is_retired = FALSE";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, equipment.equipmentName());
            statement.setString(2, equipment.category());
            statement.setString(3, equipment.location());
            setNullableDate(statement, 4, equipment.purchaseDate());
            statement.setString(5, equipment.generalNotes());
            statement.setBoolean(6, equipment.maintenanceRequired());
            setNullableInteger(statement, 7, equipment.maintenanceIntervalMonths());
            setNullableDate(statement, 8, equipment.nextMaintenanceDate());
            statement.setString(9, equipment.maintenanceStatus().name());
            statement.setLong(10, equipment.equipmentId());
            return statement.executeUpdate();
        }
    }

    @Override
    public int setMaintenanceStatus(long equipmentId, MaintenanceStatus status)
            throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        Objects.requireNonNull(status, "Maintenance status must not be null.");
        String sql = "UPDATE equipment SET maintenance_status = ?"
                + " WHERE equipment_id = ? AND maintenance_required = TRUE AND is_retired = FALSE";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, equipmentId);
            return statement.executeUpdate();
        }
    }

    @Override
    public int overrideNextMaintenanceDate(long equipmentId, LocalDate nextMaintenanceDate)
            throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        Objects.requireNonNull(nextMaintenanceDate, "Next maintenance date must not be null.");
        String sql = "UPDATE equipment SET next_maintenance_date = ?"
                + " WHERE equipment_id = ? AND maintenance_required = TRUE AND is_retired = FALSE";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(nextMaintenanceDate));
            statement.setLong(2, equipmentId);
            return statement.executeUpdate();
        }
    }

    @Override
    public EquipmentMaintenanceRecord completeMaintenance(
            long equipmentId,
            LocalDate completedOn,
            String notes,
            LocalDate nextMaintenanceOverride) throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        Objects.requireNonNull(completedOn, "Maintenance completion date must not be null.");
        String normalizedNotes = requireText(notes, "Maintenance notes");
        if (nextMaintenanceOverride != null && nextMaintenanceOverride.isBefore(completedOn)) {
            throw new IllegalArgumentException(
                    "Next maintenance date cannot be earlier than the completion date.");
        }

        try (Connection connection = databaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Equipment equipment = findByIdForUpdate(connection, equipmentId)
                        .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
                if (equipment.retired()) {
                    throw new IllegalStateException("Retired equipment cannot have maintenance recorded.");
                }
                if (!equipment.maintenanceRequired()) {
                    throw new IllegalStateException(
                            "Equipment without scheduled maintenance cannot have maintenance recorded.");
                }
                if (completedOn.isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException("Maintenance completion date cannot be in the future.");
                }
                if (completedOn.isBefore(equipment.registeredOn())) {
                    throw new IllegalArgumentException(
                            "Maintenance completion date cannot precede equipment registration.");
                }
                if (equipment.lastMaintenanceDate() != null
                        && completedOn.isBefore(equipment.lastMaintenanceDate())) {
                    throw new IllegalArgumentException(
                            "Maintenance completion date cannot precede the previous maintenance record.");
                }
                LocalDate effectiveNextMaintenanceDate = nextMaintenanceOverride != null
                        ? nextMaintenanceOverride
                        : completedOn.plusMonths(equipment.maintenanceIntervalMonths());

                long recordId = insertMaintenanceHistory(
                        connection, equipmentId, completedOn, normalizedNotes);
                updateAfterMaintenance(
                        connection, equipmentId, effectiveNextMaintenanceDate);
                connection.commit();
                return new EquipmentMaintenanceRecord(
                        recordId, equipmentId, completedOn, normalizedNotes);
            } catch (SQLException | RuntimeException failure) {
                rollback(connection, failure);
                throw failure;
            }
        }
    }

    @Override
    public List<EquipmentMaintenanceRecord> findMaintenanceHistory(long equipmentId)
            throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        String sql = "SELECT maintenance_record_id, equipment_id, completed_on, notes"
                + " FROM equipment_maintenance_history"
                + " WHERE equipment_id = ? ORDER BY completed_on DESC, maintenance_record_id DESC";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, equipmentId);
            try (ResultSet results = statement.executeQuery()) {
                List<EquipmentMaintenanceRecord> history = new ArrayList<>();
                while (results.next()) {
                    history.add(mapMaintenanceRecord(results));
                }
                return List.copyOf(history);
            }
        }
    }

    @Override
    public int retire(long equipmentId) throws SQLException {
        requirePositiveId(equipmentId, "Equipment ID");
        String sql = "UPDATE equipment SET is_retired = TRUE"
                + " WHERE equipment_id = ? AND is_retired = FALSE";
        try (Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, equipmentId);
            return statement.executeUpdate();
        }
    }

    private static Optional<Equipment> findById(Connection connection, long equipmentId)
            throws SQLException {
        String sql = EQUIPMENT_SELECT + " WHERE e.equipment_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, equipmentId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        ? Optional.of(mapEquipment(results))
                        : Optional.empty();
            }
        }
    }

    private static Optional<Equipment> findByIdForUpdate(Connection connection, long equipmentId)
            throws SQLException {
        String sql = EQUIPMENT_SELECT + " WHERE e.equipment_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, equipmentId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next()
                        ? Optional.of(mapEquipment(results))
                        : Optional.empty();
            }
        }
    }

    private static long insertMaintenanceHistory(
            Connection connection, long equipmentId, LocalDate completedOn, String notes)
            throws SQLException {
        String sql = "INSERT INTO equipment_maintenance_history"
                + " (equipment_id, completed_on, notes) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, equipmentId);
            statement.setDate(2, Date.valueOf(completedOn));
            statement.setString(3, notes);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Maintenance history insert did not return a generated ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    private static void updateAfterMaintenance(
            Connection connection,
            long equipmentId,
            LocalDate nextMaintenanceDate) throws SQLException {
        String sql = "UPDATE equipment SET maintenance_status = 'OPERATING',"
                + " next_maintenance_date = ?"
                + " WHERE equipment_id = ? AND maintenance_required = TRUE AND is_retired = FALSE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(nextMaintenanceDate));
            statement.setLong(2, equipmentId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Equipment maintenance state could not be updated.");
            }
        }
    }

    private static Equipment mapEquipment(ResultSet results) throws SQLException {
        int interval = results.getInt("maintenance_interval_months");
        Integer maintenanceIntervalMonths = results.wasNull() ? null : interval;
        return new Equipment(
                results.getLong("equipment_id"),
                results.getString("equipment_name"),
                results.getString("equipment_category"),
                results.getString("location"),
                results.getDate("registered_on").toLocalDate(),
                toLocalDate(results.getDate("purchase_date")),
                results.getString("general_notes"),
                results.getBoolean("maintenance_required"),
                maintenanceIntervalMonths,
                toLocalDate(results.getDate("next_maintenance_date")),
                toLocalDate(results.getDate("last_maintenance_date")),
                MaintenanceStatus.valueOf(results.getString("maintenance_status")),
                results.getBoolean("is_retired"));
    }

    private static EquipmentMaintenanceRecord mapMaintenanceRecord(ResultSet results)
            throws SQLException {
        return new EquipmentMaintenanceRecord(
                results.getLong("maintenance_record_id"),
                results.getLong("equipment_id"),
                results.getDate("completed_on").toLocalDate(),
                results.getString("notes"));
    }

    private static LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static void setNullableDate(
            PreparedStatement statement, int parameterIndex, LocalDate date) throws SQLException {
        if (date == null) {
            statement.setNull(parameterIndex, java.sql.Types.DATE);
        } else {
            statement.setDate(parameterIndex, Date.valueOf(date));
        }
    }

    private static void setNullableInteger(
            PreparedStatement statement, int parameterIndex, Integer value) throws SQLException {
        if (value == null) {
            statement.setNull(parameterIndex, java.sql.Types.SMALLINT);
        } else {
            statement.setInt(parameterIndex, value);
        }
    }

    private static void requirePositiveId(long id, String fieldName) {
        if (id <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }

    private static void rollback(Connection connection, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
