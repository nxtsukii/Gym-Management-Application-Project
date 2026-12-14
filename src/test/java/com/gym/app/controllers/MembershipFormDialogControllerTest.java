package com.gym.app.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.models.Member;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MembershipFormDialogControllerTest {
    @Test
    void memberSearchMatchesEmailWithoutCaseSensitivity() {
        Member member = new Member(
                17,
                "Alex Smith",
                "555-0100",
                "alex.smith@example.test",
                LocalDateTime.of(2026, 12, 1, 10, 0));

        assertTrue(MembershipFormDialogController.matchesMemberSearch(member, "ALEX.SMITH@EXAMPLE.TEST"));
        assertFalse(MembershipFormDialogController.matchesMemberSearch(member, "not-the-email"));
    }

    @Test
    void memberSearchMatchesVietnameseNamesWithoutDiacritics() {
        Member member = new Member(
                18,
                "Nguyễn Đỗ Trường An",
                "555-0101",
                "an@example.test",
                LocalDateTime.of(2026, 12, 1, 10, 0));

        assertTrue(MembershipFormDialogController.matchesMemberSearch(member, "nguyen do truong an"));
    }
}
