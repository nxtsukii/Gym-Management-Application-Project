package com.gym.app.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.app.domain.Equipment;
import com.gym.app.domain.Equipment.MaintenanceStatus;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.EquipmentMaintenanceRecord;
import com.gym.app.repository.EquipmentRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EquipmentServiceTest {
    @Test
    void firstDueDateUsesRegistrationDateAndCompletionResetsInterval() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);

        Equipment created = service.createEquipment(scheduledDraft());
        assertEquals(LocalDate.of(2026, 4, 10), created.registeredOn());
        assertEquals(LocalDate.of(2026, 7, 10), created.nextMaintenanceDate());

        clock.setDate(LocalDate.of(2026, 4, 15));
        service.completeMaintenance(
                created.equipmentId(), LocalDate.of(2026, 4, 15), "Service completed", null);

        assertEquals(
                LocalDate.of(2026, 7, 15),
                service.findEquipmentById(created.equipmentId())
                        .orElseThrow()
                        .nextMaintenanceDate());
    }

    @Test
    void unscheduledEquipmentMustBeRetiredInsteadOfMarkedUnderMaintenance() throws SQLException {
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(
                repository, Clock.fixed(Instant.parse("2026-04-10T00:00:00Z"), ZoneOffset.UTC));
        Equipment created = service.createEquipment(new EquipmentDraft(
                "Dumbbell rack",
                "Strength",
                "Floor B",
                null,
                null,
                false,
                null));

        assertThrows(
                IllegalStateException.class,
                () -> service.markUnderMaintenance(created.equipmentId()));
        assertEquals(1, service.retireEquipment(created.equipmentId()));
        assertEquals(List.of(), service.findAllActiveEquipment());
    }

    @Test
    void maintenanceAlertsIncludeDueInFourteenDaysButNotFifteen() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());

        clock.setDate(created.nextMaintenanceDate().minusDays(15));
        assertEquals(List.of(), service.findMaintenanceAlerts());

        clock.setDate(created.nextMaintenanceDate().minusDays(14));
        assertEquals(List.of(created), service.findMaintenanceAlerts());
    }

    @Test
    void rejectsFutureMaintenanceCompletionDate() throws SQLException {
        LocalDate today = LocalDate.of(2026, 4, 15);
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());
        clock.setDate(today);

        assertThrows(IllegalArgumentException.class, () -> service.completeMaintenance(
                created.equipmentId(), today.plusDays(1), "Service completed", null));
        assertEquals(created, repository.findById(created.equipmentId()).orElseThrow());
        assertEquals(List.of(), service.findMaintenanceHistory(created.equipmentId()));
    }

    @Test
    void rejectsMaintenanceCompletionBeforeRegistration() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());
        clock.setDate(LocalDate.of(2026, 4, 15));

        assertThrows(IllegalArgumentException.class, () -> service.completeMaintenance(
                created.equipmentId(), created.registeredOn().minusDays(1), "Service completed", null));
        assertEquals(created, repository.findById(created.equipmentId()).orElseThrow());
        assertEquals(List.of(), service.findMaintenanceHistory(created.equipmentId()));
    }

    @Test
    void rejectsNextMaintenanceDateBeforeRegistrationWithoutWriting() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());

        assertThrows(IllegalArgumentException.class, () -> service.overrideNextMaintenanceDate(
                created.equipmentId(), created.registeredOn().minusDays(1)));
        assertEquals(0, repository.maintenanceDateOverrideCalls);
        assertEquals(created, repository.findById(created.equipmentId()).orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void cannotDisableMaintenanceScheduleWhenDueOrOverdue(int daysAfterDue) throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());
        clock.setDate(created.nextMaintenanceDate().plusDays(daysAfterDue));

        // The stored record is Operating; the service must derive Under Maintenance from the date.
        assertEquals(MaintenanceStatus.OPERATING, created.maintenanceStatus());
        assertEquals(MaintenanceStatus.UNDER_MAINTENANCE,
                service.findEquipmentById(created.equipmentId()).orElseThrow().maintenanceStatus());
        Equipment proposed = withoutSchedule(created);

        assertThrows(IllegalStateException.class, () -> service.updateEquipment(proposed));
        assertEquals(created, repository.findById(created.equipmentId()).orElseThrow());
    }

    @Test
    void cannotDisableMaintenanceScheduleWhileUnderMaintenanceBeforeDueDate() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());
        service.markUnderMaintenance(created.equipmentId());
        Equipment underway = service.findEquipmentById(created.equipmentId()).orElseThrow();
        assertEquals(MaintenanceStatus.UNDER_MAINTENANCE, underway.maintenanceStatus());
        Equipment proposed = withoutSchedule(underway);

        assertThrows(IllegalStateException.class, () -> service.updateEquipment(proposed));
        assertEquals(underway, repository.findById(created.equipmentId()).orElseThrow());
    }

    @Test
    void canDisableMaintenanceScheduleBeforeDueDateWhenOperating() throws SQLException {
        MutableClock clock = new MutableClock(LocalDate.of(2026, 4, 10));
        MemoryEquipmentRepository repository = new MemoryEquipmentRepository();
        EquipmentService service = new EquipmentService(repository, clock);
        Equipment created = service.createEquipment(scheduledDraft());
        clock.setDate(created.nextMaintenanceDate().minusDays(1));
        Equipment proposed = withoutSchedule(created);

        assertEquals(1, service.updateEquipment(proposed));
        Equipment updated = service.findEquipmentById(created.equipmentId()).orElseThrow();
        assertFalse(updated.maintenanceRequired());
        assertEquals(proposed, updated);
    }

    private static Equipment withoutSchedule(Equipment source) {
        return new Equipment(
                source.equipmentId(), source.equipmentName(), source.category(), source.location(),
                source.registeredOn(), source.purchaseDate(), source.generalNotes(),
                false, null, null, source.lastMaintenanceDate(), MaintenanceStatus.OPERATING, false);
    }

    private static EquipmentDraft scheduledDraft() {
        return new EquipmentDraft(
                "Treadmill", "Cardio", "Floor A", null, null, true, 3);
    }

    private static final class MutableClock extends Clock {
        private LocalDate date;

        private MutableClock(LocalDate date) {
            this.date = date;
        }

        private void setDate(LocalDate date) {
            this.date = date;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            if (!ZoneOffset.UTC.equals(zone)) {
                throw new IllegalArgumentException("Test clock supports UTC only.");
            }
            return this;
        }

        @Override
        public Instant instant() {
            return date.atStartOfDay(ZoneOffset.UTC).toInstant();
        }
    }

    private static final class MemoryEquipmentRepository implements EquipmentRepository {
        private Equipment equipment;
        private int maintenanceDateOverrideCalls;
        private final List<EquipmentMaintenanceRecord> history = new ArrayList<>();

        @Override
        public Equipment create(EquipmentDraft draft, LocalDate registeredOn) {
            LocalDate purchaseDate = draft.purchaseDate() == null
                    ? registeredOn
                    : draft.purchaseDate();
            LocalDate nextDate = draft.maintenanceRequired()
                    ? registeredOn.plusMonths(draft.maintenanceIntervalMonths())
                    : null;
            equipment = new Equipment(
                    1,
                    draft.equipmentName(),
                    draft.category(),
                    draft.location(),
                    registeredOn,
                    purchaseDate,
                    draft.generalNotes(),
                    draft.maintenanceRequired(),
                    draft.maintenanceIntervalMonths(),
                    nextDate,
                    null,
                    MaintenanceStatus.OPERATING,
                    false);
            return equipment;
        }

        @Override
        public List<Equipment> findAllActive() {
            return equipment == null || equipment.retired() ? List.of() : List.of(equipment);
        }

        @Override
        public Optional<Equipment> findById(long equipmentId) {
            return equipment != null && equipment.equipmentId() == equipmentId
                    ? Optional.of(equipment)
                    : Optional.empty();
        }

        @Override
        public List<Equipment> findMaintenanceAlerts(LocalDate today, int warningDays) {
            return findAllActive().stream()
                    .filter(item -> item.needsMaintenanceAlertOn(today, warningDays))
                    .toList();
        }

        @Override
        public int update(Equipment updated) {
            equipment = updated;
            return 1;
        }

        @Override
        public int setMaintenanceStatus(long equipmentId, MaintenanceStatus status) {
            equipment = copy(equipment, status, equipment.nextMaintenanceDate(),
                    equipment.lastMaintenanceDate(), equipment.retired());
            return 1;
        }

        @Override
        public int overrideNextMaintenanceDate(long equipmentId, LocalDate nextDate) {
            maintenanceDateOverrideCalls++;
            equipment = copy(equipment, equipment.maintenanceStatus(), nextDate,
                    equipment.lastMaintenanceDate(), equipment.retired());
            return 1;
        }

        @Override
        public EquipmentMaintenanceRecord completeMaintenance(
                long equipmentId, LocalDate completedOn, String notes, LocalDate nextDate) {
            EquipmentMaintenanceRecord record = new EquipmentMaintenanceRecord(
                    history.size() + 1, equipmentId, completedOn, notes);
            history.add(record);
            LocalDate effectiveNextDate = nextDate == null
                    ? completedOn.plusMonths(equipment.maintenanceIntervalMonths())
                    : nextDate;
            equipment = copy(
                    equipment, MaintenanceStatus.OPERATING, effectiveNextDate, completedOn, false);
            return record;
        }

        @Override
        public List<EquipmentMaintenanceRecord> findMaintenanceHistory(long equipmentId) {
            return List.copyOf(history);
        }

        @Override
        public int retire(long equipmentId) {
            equipment = copy(equipment, equipment.maintenanceStatus(),
                    equipment.nextMaintenanceDate(), equipment.lastMaintenanceDate(), true);
            return 1;
        }

        private static Equipment copy(
                Equipment source,
                MaintenanceStatus status,
                LocalDate nextDate,
                LocalDate lastDate,
                boolean retired) {
            return new Equipment(
                    source.equipmentId(),
                    source.equipmentName(),
                    source.category(),
                    source.location(),
                    source.registeredOn(),
                    source.purchaseDate(),
                    source.generalNotes(),
                    source.maintenanceRequired(),
                    source.maintenanceIntervalMonths(),
                    nextDate,
                    lastDate,
                    status,
                    retired);
        }
    }
}
