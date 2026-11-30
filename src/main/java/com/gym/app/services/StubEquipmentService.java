package com.gym.app.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.gym.app.models.Equipment;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * In-memory stub service providing pre-populated gym equipment inventory
 * records.
 * Isolates equipment persistence behind a clean service boundary so a JDBC/DAO
 * implementation using parameterized queries can replace it later without
 * modifying controllers or FXML views.
 */
public class StubEquipmentService {

    private static final ObservableList<Equipment> SHARED_EQUIPMENT_STORE = FXCollections.observableArrayList();

    static {
        seedInitialRecords();
    }

    // Returns the live observable list of equipment assets for UI binding
    public ObservableList<Equipment> getAllEquipment() {
        return SHARED_EQUIPMENT_STORE;
    }

    // Looks up an equipment asset by ID (case-insensitive)
    public Optional<Equipment> findById(String equipmentId) {
        if (equipmentId == null || equipmentId.isBlank()) {
            return Optional.empty();
        }
        String normalized = equipmentId.trim();
        return SHARED_EQUIPMENT_STORE.stream()
                .filter(item -> item.getEquipmentId().equalsIgnoreCase(normalized))
                .findFirst();
    }

    // Checks whether an Equipment ID already exists, excluding a specific record
    public boolean isDuplicateId(String candidateId, Equipment excludedRecord) {
        if (candidateId == null || candidateId.isBlank()) {
            return false;
        }
        String normalized = candidateId.trim();
        return SHARED_EQUIPMENT_STORE.stream()
                .anyMatch(item -> item != excludedRecord
                        && item.getEquipmentId().equalsIgnoreCase(normalized));
    }

    // Checks whether a non-empty Serial Number already exists on another asset
    public boolean isDuplicateSerialNumber(String candidateSerial, Equipment excludedRecord) {
        if (candidateSerial == null || candidateSerial.isBlank()) {
            return false;
        }
        String normalized = candidateSerial.trim();
        return SHARED_EQUIPMENT_STORE.stream()
                .filter(item -> item != excludedRecord)
                .map(Equipment::getSerialNumber)
                .anyMatch(existing -> existing != null
                        && !existing.isBlank()
                        && existing.equalsIgnoreCase(normalized));
    }

    // Resets the in-memory equipment store back to its default seeded records
    public static synchronized void resetToDefaults() {
        SHARED_EQUIPMENT_STORE.clear();
        seedInitialRecords();
    }

    private static void seedInitialRecords() {
        LocalDate today = LocalDate.now();
        SHARED_EQUIPMENT_STORE.addAll(List.of(
                new Equipment(
                        "EQP-1001",
                        "Commercial Treadmill T90",
                        "Cardio",
                        "Life Fitness Integrity+",
                        "LF-T90-88412",
                        "Cardio Deck - Zone A",
                        today.minusYears(2).minusMonths(3),
                        today.minusMonths(1),
                        today.plusMonths(2),
                        "Operational",
                        "Belt tension and motor calibration verified."),
                new Equipment(
                        "EQP-1002",
                        "Olympic Squat Power Rack",
                        "Strength",
                        "Rogue Monster Lite RML-490",
                        "RG-RML-30194",
                        "Free Weights - Zone B",
                        today.minusYears(3),
                        today.minusMonths(4),
                        today.plusMonths(2),
                        "Operational",
                        "Includes J-cups, safety spotter arms, and pull-up bar."),
                new Equipment(
                        "EQP-1003",
                        "Dual Adjustable Pulley Cable",
                        "Cable & Functional",
                        "Technogym Kinesis Dual",
                        "TG-KD-55201",
                        "Functional Floor - Zone C",
                        today.minusYears(1).minusMonths(8),
                        today.minusMonths(6),
                        today.minusDays(5),
                        "Needs Maintenance",
                        "Left pulley cable shows minor fraying; replacement cable ordered."),
                new Equipment(
                        "EQP-1004",
                        "Concept2 RowErg Indoor Rower",
                        "Cardio",
                        "Concept2 Model D PM5",
                        "C2-PM5-77410",
                        "Cardio Deck - Zone A",
                        today.minusYears(1).minusMonths(2),
                        today.minusWeeks(3),
                        today.plusMonths(2).plusWeeks(1),
                        "Operational",
                        "Flywheel damper cleaned and PM5 firmware updated."),
                new Equipment(
                        "EQP-1005",
                        "45-Degree Plate-Loaded Leg Press",
                        "Strength",
                        "Hammer Strength Linear",
                        "HS-LP45-19044",
                        "Heavy Strength - Zone B",
                        today.minusYears(4),
                        today.minusMonths(8),
                        null,
                        "Out of Service",
                        "Linear guide bearing seized; tagged out awaiting technician."),
                new Equipment(
                        "EQP-1006",
                        "StairMaster Gauntlet StepMill",
                        "Cardio",
                        "Core Health 8G Series",
                        "SM-8G-61209",
                        "Cardio Deck - Zone A",
                        today.minusYears(2).minusMonths(6),
                        today.minusMonths(5),
                        today,
                        "Needs Maintenance",
                        "Step brake sensor triggers intermittent warning at level 12+."),
                new Equipment(
                        "EQP-1007",
                        "Hex Rubber Dumbbell Set (2.5-50kg)",
                        "Free Weights",
                        "Eleiko Vulcano Rack",
                        "EL-VR-44018",
                        "Free Weights - Zone B",
                        today.minusYears(1),
                        null,
                        today.plusMonths(6),
                        "Operational",
                        "Complete 20-pair set with 3-tier storage rack."),
                new Equipment(
                        "EQP-1008",
                        "Seated Chest Press Machine",
                        "Strength",
                        "Matrix Ultra G7-S13",
                        "MX-G7-90821",
                        "Selectorized Line - Zone C",
                        today.minusYears(3).minusMonths(5),
                        today.minusMonths(9),
                        null,
                        "Out of Service",
                        "Main weight-stack selector pin housing cracked; retired pending disposal.")));
    }
}