package com.gym.app.services;

import com.gym.app.domain.Equipment;
import com.gym.app.domain.Equipment.MaintenanceStatus;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.EquipmentMaintenanceRecord;
import com.gym.app.repository.EquipmentRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class EquipmentService {
    public static final int MAINTENANCE_WARNING_DAYS = 14;

    private final EquipmentRepository equipmentRepository;
    private final Clock clock;

    public EquipmentService(EquipmentRepository equipmentRepository) {
        this(equipmentRepository, Clock.systemDefaultZone());
    }

    EquipmentService(EquipmentRepository equipmentRepository, Clock clock) {
        this.equipmentRepository = Objects.requireNonNull(
                equipmentRepository, "Equipment repository must not be null.");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null.");
    }

    public Equipment createEquipment(EquipmentDraft draft) throws SQLException {
        Objects.requireNonNull(draft, "Equipment draft must not be null.");
        LocalDate today = LocalDate.now(clock);
        if (draft.purchaseDate() != null && draft.purchaseDate().isAfter(today)) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }
        return equipmentRepository.create(draft, today).withStatusOn(today);
    }

    public List<Equipment> findAllActiveEquipment() throws SQLException {
        LocalDate today = LocalDate.now(clock);
        return equipmentRepository.findAllActive().stream()
                .map(equipment -> equipment.withStatusOn(today))
                .toList();
    }

    public Optional<Equipment> findEquipmentById(long equipmentId) throws SQLException {
        LocalDate today = LocalDate.now(clock);
        return equipmentRepository.findById(equipmentId)
                .map(equipment -> equipment.withStatusOn(today));
    }

    public List<Equipment> findMaintenanceAlerts() throws SQLException {
        LocalDate today = LocalDate.now(clock);
        return equipmentRepository.findMaintenanceAlerts(today, MAINTENANCE_WARNING_DAYS).stream()
                .map(equipment -> equipment.withStatusOn(today))
                .toList();
    }

    public int updateEquipment(Equipment equipment) throws SQLException {
        Objects.requireNonNull(equipment, "Equipment must not be null.");
        if (equipment.retired()) {
            throw new IllegalArgumentException("Retired equipment cannot be updated.");
        }
        LocalDate today = LocalDate.now(clock);
        if (equipment.purchaseDate() != null && equipment.purchaseDate().isAfter(today)) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }

        Equipment current = equipmentRepository.findById(equipment.equipmentId())
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        if (current.retired()) {
            throw new IllegalStateException("Retired equipment cannot be updated.");
        }
        if (current.maintenanceRequired() && !equipment.maintenanceRequired()
                && current.statusOn(today) == MaintenanceStatus.UNDER_MAINTENANCE) {
            throw new IllegalStateException(
                    "Complete maintenance or retire the equipment before disabling its schedule.");
        }
        if (!current.maintenanceRequired() && equipment.maintenanceRequired()
                && equipment.nextMaintenanceDate() == null) {
            throw new IllegalArgumentException(
                    "Set the first due date when enabling scheduled maintenance for existing equipment.");
        }
        return equipmentRepository.update(equipment);
    }

    public int markUnderMaintenance(long equipmentId) throws SQLException {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        if (equipment.retired()) {
            throw new IllegalStateException("Retired equipment cannot be marked Under Maintenance.");
        }
        if (!equipment.maintenanceRequired()) {
            throw new IllegalStateException(
                    "Equipment without scheduled maintenance must be retired if it breaks.");
        }
        return equipmentRepository.setMaintenanceStatus(
                equipmentId, MaintenanceStatus.UNDER_MAINTENANCE);
    }

    public int overrideNextMaintenanceDate(long equipmentId, LocalDate nextMaintenanceDate)
            throws SQLException {
        Objects.requireNonNull(nextMaintenanceDate, "Next maintenance date must not be null.");
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        requireActiveScheduledEquipment(equipment);
        if (equipment.lastMaintenanceDate() != null
                && nextMaintenanceDate.isBefore(equipment.lastMaintenanceDate())) {
            throw new IllegalArgumentException(
                    "Next maintenance date cannot precede the previous maintenance record.");
        }
        if (nextMaintenanceDate.isBefore(equipment.registeredOn())) {
            throw new IllegalArgumentException("Next maintenance date cannot precede registration.");
        }
        return equipmentRepository.overrideNextMaintenanceDate(equipmentId, nextMaintenanceDate);
    }

    public EquipmentMaintenanceRecord completeMaintenance(
            long equipmentId,
            LocalDate completedOn,
            String notes,
            LocalDate nextMaintenanceOverride) throws SQLException {
        Objects.requireNonNull(completedOn, "Maintenance completion date must not be null.");
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        requireActiveScheduledEquipment(equipment);

        LocalDate today = LocalDate.now(clock);
        if (completedOn.isAfter(today)) {
            throw new IllegalArgumentException("Maintenance completion date cannot be in the future.");
        }
        if (completedOn.isBefore(equipment.registeredOn())) {
            throw new IllegalArgumentException("Maintenance completion date cannot precede registration.");
        }
        if (equipment.lastMaintenanceDate() != null
                && completedOn.isBefore(equipment.lastMaintenanceDate())) {
            throw new IllegalArgumentException(
                    "Maintenance completion date cannot precede the previous maintenance record.");
        }

        LocalDate nextMaintenanceDate = nextMaintenanceOverride != null
                ? nextMaintenanceOverride
                : completedOn.plusMonths(equipment.maintenanceIntervalMonths());
        if (nextMaintenanceDate.isBefore(completedOn)) {
            throw new IllegalArgumentException(
                    "Next maintenance date cannot be earlier than the completion date.");
        }
        return equipmentRepository.completeMaintenance(
                equipmentId, completedOn, notes, nextMaintenanceOverride);
    }

    public List<EquipmentMaintenanceRecord> findMaintenanceHistory(long equipmentId)
            throws SQLException {
        equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        return equipmentRepository.findMaintenanceHistory(equipmentId);
    }

    public int retireEquipment(long equipmentId) throws SQLException {
        equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment does not exist."));
        return equipmentRepository.retire(equipmentId);
    }

    private static void requireActiveScheduledEquipment(Equipment equipment) {
        if (equipment.retired()) {
            throw new IllegalStateException("Retired equipment cannot be maintained.");
        }
        if (!equipment.maintenanceRequired()) {
            throw new IllegalStateException(
                    "Equipment without scheduled maintenance must be retired if it breaks.");
        }
    }
}
