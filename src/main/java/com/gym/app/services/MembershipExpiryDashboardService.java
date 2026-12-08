package com.gym.app.services;

import com.gym.app.domain.Member;
import com.gym.app.domain.Membership;
import com.gym.app.models.AlertItemDTO;
import com.gym.app.models.AlertItemDTO.Category;
import com.gym.app.models.AlertItemDTO.Severity;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class MembershipExpiryDashboardService implements IDashboardService {
    private static final int ALERT_WINDOW_DAYS = 14;

    private final MemberService memberService;
    private final MembershipService membershipService;

    public MembershipExpiryDashboardService(
            MemberService memberService, MembershipService membershipService) {
        this.memberService = Objects.requireNonNull(
                memberService, "Member service must not be null.");
        this.membershipService = Objects.requireNonNull(
                membershipService, "Membership service must not be null.");
    }

    @Override
    public List<AlertItemDTO> getActiveAlerts() throws SQLException {
        return buildAlerts(
                memberService.findAllMembers(),
                membershipService.findAllMemberships(),
                LocalDate.now());
    }

    static List<AlertItemDTO> buildAlerts(
            List<Member> members, List<Membership> memberships, LocalDate today) {
        Objects.requireNonNull(members, "Members must not be null.");
        Objects.requireNonNull(memberships, "Memberships must not be null.");
        Objects.requireNonNull(today, "Today must not be null.");

        Map<Long, Member> membersById = new HashMap<>();
        for (Member member : members) {
            membersById.put(member.memberId(), member);
        }

        LocalDate latestAlertDate = today.plusDays(ALERT_WINDOW_DAYS);
        return memberships.stream()
                .filter(Membership::enabled)
                .filter(membership -> !membership.startDate().isAfter(today))
                .filter(membership -> !membership.endDate().isAfter(latestAlertDate))
                .sorted(Comparator.comparing(Membership::endDate)
                        .thenComparingLong(Membership::membershipId))
                .map(membership -> toAlert(
                        membership,
                        Objects.requireNonNull(
                                membersById.get(membership.memberId()),
                                "Membership references a missing member."),
                        today))
                .toList();
    }

    private static AlertItemDTO toAlert(
            Membership membership, Member member, LocalDate today) {
        boolean expired = membership.endDate().isBefore(today);
        long days = Math.abs(ChronoUnit.DAYS.between(today, membership.endDate()));
        String title = expired ? "Membership expired" : "Membership expiring soon";
        String detail = expired
                ? member.fullName() + " (Member " + member.memberId()
                        + ") — membership expired " + days + " day(s) ago."
                : member.fullName() + " (Member " + member.memberId()
                        + ") — membership expires in " + days + " day(s).";

        return new AlertItemDTO(
                "MEM-" + membership.membershipId(),
                Category.MEMBERSHIP_EXPIRY,
                Long.toString(membership.membershipId()),
                title,
                detail,
                membership.endDate(),
                expired ? Severity.OVERDUE : Severity.WARNING);
    }
}
