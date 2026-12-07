package com.gym.app.repository;

import com.gym.app.domain.Equipment;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.EquipmentMaintenanceRecord;
import com.gym.app.domain.Equipment.MaintenanceStatus;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EquipmentRepository {
    Equipment create(EquipmentDraft draft, LocalDate registeredOn) throws SQLException;

    List<Equipment> findAllActive() throws SQLException;

    Optional<Equipment> findById(long equipmentId) throws SQLException;

    List<Equipment> findMaintenanceAlerts(LocalDate today, int warningDays) throws SQLException;

    int update(Equipment equipment) throws SQLException;

    int setMaintenanceStatus(long equipmentId, MaintenanceStatus status) throws SQLException;

    int overrideNextMaintenanceDate(long equipmentId, LocalDate nextMaintenanceDate)
            throws SQLException;

    EquipmentMaintenanceRecord completeMaintenance(
            long equipmentId,
            LocalDate completedOn,
            String notes,
            LocalDate nextMaintenanceOverride) throws SQLException;

    List<EquipmentMaintenanceRecord> findMaintenanceHistory(long equipmentId) throws SQLException;

    int retire(long equipmentId) throws SQLException;
}
