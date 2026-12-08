package com.gym.app.controllers;

import java.util.Locale;

import com.gym.app.domain.Personnel.PersonnelStatus;
import com.gym.app.domain.Personnel.PersonnelType;
import com.gym.app.domain.PersonnelDraft;
import com.gym.app.models.CheckInRecord;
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