package com.gym.app.repository;

import com.gym.app.domain.Attendance;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface AttendanceRepository {
    List<Attendance> findAll() throws SQLException;

    Attendance checkIn(long membershipId, LocalDateTime checkinAt) throws SQLException;
}
