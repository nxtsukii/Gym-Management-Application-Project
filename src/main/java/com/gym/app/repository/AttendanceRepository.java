package com.gym.app.repository;

import com.gym.app.domain.Attendance;
import java.sql.SQLException;
import java.time.LocalDateTime;

public interface AttendanceRepository {
    Attendance checkIn(long membershipId, LocalDateTime checkinAt) throws SQLException;
}
