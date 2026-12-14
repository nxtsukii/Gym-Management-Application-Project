package com.gym.app.controllers;

import java.time.LocalDate;
import java.util.Locale;

import com.gym.app.domain.Equipment.MaintenanceStatus;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import com.gym.app.domain.PersonnelDraft;
import com.gym.app.models.CheckInRecord;
import com.gym.app.models.Equipment;
import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.models.PaymentRecord;
import com.gym.app.models.Personnel;

final class DatabaseModelMapper {
    private DatabaseModelMapper() {
    }

    static Member toUi(com.gym.app.domain.Member member) {
        return new Member(
                Math.toIntExact(member.memberId()),
                member.fullName(),
                member.phone(),
                member.email(),
                member.joinedAt());
    }

    static com.gym.app.domain.Member toDomain(Member member) {
        return new com.gym.app.domain.Member(
                member.getMemberId(),
                member.getFullName(),
                member.getPhone(),
                member.getEmail(),
                member.getJoinedAt());
    }

    static Membership toUi(com.gym.app.domain.Membership membership) {
        return new Membership(
                Math.toIntExact(membership.membershipId()),
                Math.toIntExact(membership.memberId()),
                membership.startDate(),
                membership.endDate(),
                membership.fee(),
                membership.enabled());
    }

    static PaymentRecord toUi(com.gym.app.domain.Payment payment) {
        return new PaymentRecord(
                Math.toIntExact(payment.paymentId()),
                Math.toIntExact(payment.membershipId()),
                payment.amount(),
                payment.paidAt());
    }

    static CheckInRecord toUi(com.gym.app.domain.Attendance attendance) {
        return new CheckInRecord(
                Math.toIntExact(attendance.attendanceId()),
                Math.toIntExact(attendance.membershipId()),
                attendance.checkinAt());
    }

    static Personnel toUi(com.gym.app.domain.Personnel personnel) {
        String roleDetail = personnel.personnelType() == PersonnelType.STAFF
                ? personnel.staffShift()
                : personnel.trainerSpecialty();
        return new Personnel(
                Long.toString(personnel.personnelId()),
                personnel.fullName(),
                toUiPosition(personnel.personnelType()),
                personnel.phone(),
                personnel.email(),
                roleDetail,
                0.0,
                toUiStatus(personnel.status()));
    }

    static PersonnelDraft toPersonnelDraft(
            String fullName,
            String phone,
            String email,
            String position,
            String status,
            String roleDetail) {
        PersonnelType personnelType = toDomainPersonnelType(position);
        String normalizedDetail = normalizeOptionalText(roleDetail);
        String staffShift = personnelType == PersonnelType.STAFF ? normalizedDetail : null;
        String trainerSpecialty = personnelType == PersonnelType.PERSONAL_TRAINER ? normalizedDetail : null;
        return new PersonnelDraft(
                fullName,
                phone,
                normalizeOptionalText(email),
                personnelType,
                toDomainPersonnelStatus(status),
                staffShift,
                trainerSpecialty);
    }

    static com.gym.app.domain.Personnel toDomain(
            long personnelId,
            String fullName,
            String phone,
            String email,
            String position,
            String status,
            String roleDetail) {
        PersonnelType personnelType = toDomainPersonnelType(position);
        String normalizedDetail = normalizeOptionalText(roleDetail);
        String staffShift = personnelType == PersonnelType.STAFF ? normalizedDetail : null;
        String trainerSpecialty = personnelType == PersonnelType.PERSONAL_TRAINER ? normalizedDetail : null;
        return new com.gym.app.domain.Personnel(
                personnelId,
                fullName,
                phone,
                normalizeOptionalText(email),
                personnelType,
                toDomainPersonnelStatus(status),
                staffShift,
                trainerSpecialty);
    }

    static com.gym.app.domain.Personnel toDomain(Personnel personnel) {
        long parsedId = Long.parseLong(personnel.getPersonnelId().trim());
        return toDomain(
                parsedId,
                personnel.getFullName(),
                personnel.getPhone(),
                personnel.getEmail(),
                personnel.getPosition(),
                personnel.getStatus(),
                personnel.getSpecialtyOrShift());
    }

    static Equipment toUi(com.gym.app.domain.Equipment equipment) {
        LocalDate today = LocalDate.now();
        return new Equipment(
                equipment.equipmentId(),
                equipment.equipmentName(),
                equipment.category(),
                equipment.location(),
                equipment.registeredOn(),
                equipment.purchaseDate(),
                equipment.generalNotes(),
                equipment.maintenanceRequired(),
                equipment.maintenanceIntervalMonths(),
                equipment.nextMaintenanceDate(),
                equipment.lastMaintenanceDate(),
                toUiEquipmentStatus(equipment.statusOn(today)),
                equipment.retired());
    }

    static EquipmentDraft toEquipmentDraft(
            String equipmentName,
            String category,
            String location,
            LocalDate purchaseDate,
            String generalNotes,
            boolean maintenanceRequired,
            Integer maintenanceIntervalMonths) {
        return new EquipmentDraft(
                equipmentName,
                category,
                location,
                purchaseDate,
                normalizeOptionalText(generalNotes),
                maintenanceRequired,
                maintenanceRequired ? maintenanceIntervalMonths : null);
    }

    static com.gym.app.domain.Equipment toDomain(Equipment equipment) {
        boolean scheduled = equipment.isMaintenanceRequired();
        MaintenanceStatus domainStatus = scheduled
                ? toDomainEquipmentStatus(equipment.getStatus())
                : MaintenanceStatus.OPERATING;
        return new com.gym.app.domain.Equipment(
                equipment.getEquipmentId(),
                equipment.getName(),
                equipment.getCategory(),
                equipment.getLocationZone(),
                equipment.getRegisteredOn(),
                equipment.getPurchaseDate(),
                normalizeOptionalText(equipment.getNotes()),
                scheduled,
                scheduled ? equipment.getMaintenanceIntervalMonths() : null,
                scheduled ? equipment.getNextMaintenanceDate() : null,
                equipment.getLastMaintenanceDate(),
                domainStatus,
                equipment.isRetired());
    }

    private static String toUiEquipmentStatus(MaintenanceStatus status) {
        return switch (status) {
            case OPERATING -> "Operating";
            case UNDER_MAINTENANCE -> "Under Maintenance";
        };
    }

    private static MaintenanceStatus toDomainEquipmentStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "OPERATING" -> MaintenanceStatus.OPERATING;
            case "UNDER MAINTENANCE", "UNDER_MAINTENANCE" -> MaintenanceStatus.UNDER_MAINTENANCE;
            default -> throw new IllegalArgumentException("Unsupported equipment status: " + status);
        };
    }

    private static String toUiPosition(PersonnelType personnelType) {
        return switch (personnelType) {
            case STAFF -> "Staff";
            case PERSONAL_TRAINER -> "Personal Trainer";
        };
    }

    private static PersonnelType toDomainPersonnelType(String position) {
        String normalized = position == null ? "" : position.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "STAFF" -> PersonnelType.STAFF;
            case "PERSONAL TRAINER", "PERSONAL_TRAINER" -> PersonnelType.PERSONAL_TRAINER;
            default -> throw new IllegalArgumentException("Unsupported personnel position: " + position);
        };
    }

    private static String toUiStatus(PersonnelStatus status) {
        return switch (status) {
            case ACTIVE -> "Active";
            case ON_LEAVE -> "On Leave";
            case INACTIVE -> "Inactive";
        };
    }

    private static PersonnelStatus toDomainPersonnelStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ACTIVE" -> PersonnelStatus.ACTIVE;
            case "ON LEAVE", "ON_LEAVE" -> PersonnelStatus.ON_LEAVE;
            case "INACTIVE" -> PersonnelStatus.INACTIVE;
            default -> throw new IllegalArgumentException("Unsupported personnel status: " + status);
        };
    }

    private static String normalizeOptionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}