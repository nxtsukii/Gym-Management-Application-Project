package com.gym.app.models;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.time.LocalDateTime;
import java.util.Objects;

public class CheckInRecord {

    private final IntegerProperty attendanceId = new SimpleIntegerProperty();
    private final IntegerProperty membershipId = new SimpleIntegerProperty();
    private final ObjectProperty<LocalDateTime> checkinAt = new SimpleObjectProperty<>();

    public CheckInRecord(int attendanceId, int membershipId, LocalDateTime checkinAt) {
        this.attendanceId.set(attendanceId);
        this.membershipId.set(membershipId);
        this.checkinAt.set(Objects.requireNonNull(checkinAt, "Check-in time must not be null."));
    }

    public int getAttendanceId() {
        return attendanceId.get();
    }

    public void setAttendanceId(int attendanceId) {
        this.attendanceId.set(attendanceId);
    }

    public IntegerProperty attendanceIdProperty() {
        return attendanceId;
    }

    public int getMembershipId() {
        return membershipId.get();
    }

    public void setMembershipId(int membershipId) {
        this.membershipId.set(membershipId);
    }

    public IntegerProperty membershipIdProperty() {
        return membershipId;
    }

    public LocalDateTime getCheckinAt() {
        return checkinAt.get();
    }

    public void setCheckinAt(LocalDateTime checkinAt) {
        this.checkinAt.set(Objects.requireNonNull(checkinAt, "Check-in time must not be null."));
    }

    public ObjectProperty<LocalDateTime> checkinAtProperty() {
        return checkinAt;
    }
}
