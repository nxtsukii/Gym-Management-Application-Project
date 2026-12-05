package com.gym.app.repository;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.gym.app.database.DatabaseConnection;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class JdbcMembershipRepositoryTest {
    @Test
    void rejectsFractionalFeeBeforeConnectingToDatabase() {
        MembershipRepository repository =
                new JdbcMembershipRepository(new DatabaseConnection());

        assertThrows(
                IllegalArgumentException.class,
                () -> repository.createWithPayment(
                        1,
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 31),
                        new BigDecimal("10.50")));
    }
}
