package com.gym.app.controllers;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.app.models.Member;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class MemberManagementControllerTest {
    @Test
    void memberDirectorySearchMatchesVietnameseNamesWithoutDiacritics() {
        Member member = new Member(
                18,
                "Nguyễn Đỗ Trường An",
                "555-0101",
                "an@example.test",
                LocalDateTime.of(2026, 12, 1, 10, 0));

        assertTrue(MemberManagementController.matchesMemberSearch(member, "nguyen"));
        assertTrue(MemberManagementController.matchesMemberSearch(member, "DO"));
    }
}
