package com.gym.app.controllers;

import com.gym.app.models.CheckInRecord;
import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.models.PaymentRecord;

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
}
