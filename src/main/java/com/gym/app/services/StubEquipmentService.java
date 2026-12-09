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
                seedInitialData();
        }

        private static void seedInitialData() {
                if (!SHARED_EQUIPMENT_STORE.isEmpty()) {
                        return;
                }

                LocalDate today = LocalDate.now();
                LocalDate eq1Registered = today.minusYears(2).minusMonths(3);
                LocalDate eq2Registered = today.minusYears(1).minusMonths(8);
                LocalDate eq3Registered = today.minusYears(1).minusMonths(2);
                LocalDate eq4Registered = today.minusMonths(10);
                LocalDate eq5Registered = today.minusMonths(6);

                SHARED_EQUIPMENT_STORE.addAll(List.of(
                                new Equipment(
                                                1001L,
                                                "Commercial Treadmill T90",
                                                "Cardio",
                                                "Cardio Deck - Zone A",
                                                eq1Registered,
                                                eq1Registered,
                                                "Belt tension and motor calibration verified.",
                                                true,
                                                3,
                                                today.plusMonths(2),
                                                today.minusMonths(1),
                                                "Operating",
                                                false),
                                new Equipment(
                                                1002L,
                                                "Concept2 RowErg",
                                                "Cardio",
                                                "Cardio Deck - Zone A",
                                                eq2Registered,
                                                eq2Registered,
                                                "Chain lubricated and PM5 monitor battery replaced.",
                                                true,
                                                3,
                                                today.plusDays(10),
                                                today.minusMonths(2).minusDays(20),
                                                "Operating",
                                                false),
                                new Equipment(
                                                1003L,
                                                "Dual Adjustable Pulley Cable Machine",
                                                "Cable & Functional",
                                                "Functional Zone - Bay 2",
                                                eq3Registered,
                                                eq3Registered,
                                                "Frayed left steel cable awaiting replacement spool.",
                                                true,
                                                6,
                                                today,
                                                today.minusMonths(6),
                                                "Under Maintenance",
                                                false),
                                new Equipment(
                                                1004L,
                                                "Power Rack & Lifting Platform",
                                                "Strength",
                                                "Strength Floor - Zone B",
                                                eq4Registered,
                                                eq4Registered,
                                                "J-hooks and safety spotter arms inspected.",
                                                true,
                                                6,
                                                today.plusMonths(4),
                                                today.minusMonths(2),
                                                "Operating",
                                                false),
                                new Equipment(
                                                1005L,
                                                "Olympic Barbell 20kg",
                                                "Free Weights",
                                                "Free Weights - Zone B",
                                                eq5Registered,
                                                eq5Registered,
                                                "No routine maintenance schedule required.",
                                                false,
                                                null,
                                                null,
                                                null,
                                                "Operating",
                                                false)));
        }

        public ObservableList<Equipment> getAllEquipment() {
                return SHARED_EQUIPMENT_STORE;
        }

        public Optional<Equipment> findById(long equipmentId) {
                return SHARED_EQUIPMENT_STORE.stream()
                                .filter(item -> item.getEquipmentId() == equipmentId)
                                .findFirst();
        }

        public void addEquipment(Equipment equipment) {
                SHARED_EQUIPMENT_STORE.add(equipment);
        }

        public boolean removeEquipment(long equipmentId) {
                return SHARED_EQUIPMENT_STORE.removeIf(item -> item.getEquipmentId() == equipmentId);
        }

        public long generateNextId() {
                return SHARED_EQUIPMENT_STORE.stream()
                                .mapToLong(Equipment::getEquipmentId)
                                .max()
                                .orElse(1000L) + 1L;
        }
}