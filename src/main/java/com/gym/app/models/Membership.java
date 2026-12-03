package com.gym.app.models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

public class Membership {

    private final IntegerProperty membershipId = new SimpleIntegerProperty();
    private final IntegerProperty memberId = new SimpleIntegerProperty();
    private final ObjectProperty<LocalDate> startDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> endDate = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> fee = new SimpleObjectProperty<>();
    private final BooleanProperty enabled = new SimpleBooleanProperty();

    public Membership(int membershipId,
                      int memberId,
                      LocalDate startDate,
                      LocalDate endDate,
                      BigDecimal fee,
                      boolean enabled) {
        setMembershipId(membershipId);
        setMemberId(memberId);
        setStartDate(Objects.requireNonNull(startDate, "Start date must not be null."));
        setEndDate(Objects.requireNonNull(endDate, "End date must not be null."));
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date must not be before start date.");
        }
        setFee(Objects.requireNonNull(fee, "Fee must not be null."));
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("Fee must be non-negative.");
        }
        setEnabled(enabled);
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

    public int getMemberId() {
        return memberId.get();
    }

    public void setMemberId(int memberId) {
        this.memberId.set(memberId);
    }

    public IntegerProperty memberIdProperty() {
        return memberId;
    }

    public LocalDate getStartDate() {
        return startDate.get();
    }

    public void setStartDate(LocalDate startDate) {
        LocalDate value = Objects.requireNonNull(startDate, "Start date must not be null.");
        LocalDate currentEnd = endDate.get();
        if (currentEnd != null && value.isAfter(currentEnd)) {
            throw new IllegalArgumentException("Start date must not be after end date.");
        }
        this.startDate.set(value);
    }

    public ObjectProperty<LocalDate> startDateProperty() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate.get();
    }

    public void setEndDate(LocalDate endDate) {
        LocalDate value = Objects.requireNonNull(endDate, "End date must not be null.");
        LocalDate currentStart = startDate.get();
        if (currentStart != null && value.isBefore(currentStart)) {
            throw new IllegalArgumentException("End date must not be before start date.");
        }
        this.endDate.set(value);
    }

    public ObjectProperty<LocalDate> endDateProperty() {
        return endDate;
    }

    public BigDecimal getFee() {
        return fee.get();
    }

    public void setFee(BigDecimal fee) {
        BigDecimal value = Objects.requireNonNull(fee, "Fee must not be null.");
        if (value.signum() < 0) {
            throw new IllegalArgumentException("Fee must be non-negative.");
        }
        this.fee.set(value);
    }

    public ObjectProperty<BigDecimal> feeProperty() {
        return fee;
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    public void setEnabled(boolean enabled) {
        this.enabled.set(enabled);
    }

    public BooleanProperty enabledProperty() {
        return enabled;
    }

    public String getDerivedStatus() {
        return getDerivedStatus(LocalDate.now());
    }

    public String getDerivedStatus(LocalDate today) {
        if (!isEnabled()) {
            return "Inactive";
        }
        if (today.isBefore(startDate.get())) {
            return "Inactive";
        }
        if (today.isAfter(endDate.get())) {
            return "Expired";
        }
        return "Active";
    }

    public boolean overlaps(LocalDate candidateStart, LocalDate candidateEnd) {
        return !candidateStart.isAfter(endDate.get())
                && !startDate.get().isAfter(candidateEnd);
    }
}
