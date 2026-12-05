package com.gym.app.services;

import com.gym.app.domain.Attendance;
import com.gym.app.repository.AttendanceRepository;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class CheckInService {
    private final AttendanceRepository attendanceRepository;

    public CheckInService(AttendanceRepository attendanceRepository) {
        this.attendanceRepository = Objects.requireNonNull(
                attendanceRepository, "Attendance repository must not be null.");
    }

    public Attendance checkIn(long membershipId) throws SQLException {
        return attendanceRepository.checkIn(membershipId, LocalDateTime.now());
    }

    public List<Attendance> findAllCheckIns() throws SQLException {
        return attendanceRepository.findAll();
    }
}
