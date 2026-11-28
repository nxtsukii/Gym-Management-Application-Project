package com.gym.app.models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

public class Fee {

    public enum Category {
        MEMBERSHIP_FEE("Membership Fee"),
        SERVICE_FEE("Service Fee"),
        PRODUCT_FEE("Product Fee"),
        OTHER_FEE("Other Fee");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Status {
        UNPAID("Unpaid"),
        OVERDUE("Overdue"),
        PAID("Paid"),
        CANCELLED("Cancelled");

        private final String displayName;

        Status(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final String feeId;
    private final String memberId;
    private final String memberName;
    private final Category category;
    private final String description;
    private final BigDecimal amount;
    private final LocalDate dueDate;
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>();

    public Fee(String feeId,
               String memberId,
               String memberName,
               Category category,
               String description,
               BigDecimal amount,
               LocalDate dueDate,
               Status status) {
        this.feeId = requireText(feeId, "Fee ID");
        this.memberId = optionalText(memberId, "Member ID");
        this.memberName = optionalText(memberName, "Member name");
        if ((this.memberId == null) != (this.memberName == null)) {
            throw new IllegalArgumentException("Member ID and member name must both be provided or omitted.");
        }
        this.category = Objects.requireNonNull(category, "Fee category must not be null.");
        this.description = requireText(description, "Description");
        this.amount = Objects.requireNonNull(amount, "Fee amount must not be null.");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Fee amount must be greater than zero.");
        }
        this.dueDate = Objects.requireNonNull(dueDate, "Fee due date must not be null.");
        this.status.set(Objects.requireNonNull(status, "Fee status must not be null."));
    }

    public String getFeeId() {
        return feeId;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getMemberName() {
        return memberName;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Status getStatus() {
        return status.get();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    public void markPaid() {
        if (getStatus() != Status.UNPAID && getStatus() != Status.OVERDUE) {
            throw new IllegalStateException("Only unpaid or overdue fees can be marked as paid.");
        }
        status.set(Status.PAID);
    }

    public void restoreAfterPaymentVoid(LocalDate statusDate) {
        Objects.requireNonNull(statusDate, "Status date must not be null.");
        if (getStatus() != Status.PAID) {
            throw new IllegalStateException("Only paid fees can be restored after a payment is voided.");
        }
        status.set(dueDate.isBefore(statusDate) ? Status.OVERDUE : Status.UNPAID);
    }

    public void restoreStatusAfterPaymentFailure(Status previousStatus) {
        Objects.requireNonNull(previousStatus, "Previous fee status must not be null.");
        if (getStatus() != Status.PAID) {
            throw new IllegalStateException("Only paid fees can be restored after a payment recording failure.");
        }
        if (previousStatus != Status.UNPAID && previousStatus != Status.OVERDUE) {
            throw new IllegalArgumentException("Only unpaid or overdue status can be restored after payment failure.");
        }
        status.set(previousStatus);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }

    private static String optionalText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requireText(value, fieldName);
    }
}
