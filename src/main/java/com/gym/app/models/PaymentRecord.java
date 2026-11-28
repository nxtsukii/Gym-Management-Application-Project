package com.gym.app.models;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public record PaymentRecord(
        String paymentId,
        String feeId,
        String memberId,
        String memberName,
        BigDecimal amount,
        LocalDate paymentDate,
        PaymentMethod paymentMethod,
        String recordingStaffId,
        String recordingStaffName,
        Status status,
        String voidReason,
        LocalDateTime voidDate,
        String voidingStaffId,
        String voidingStaffName) {

    public enum PaymentMethod {
        CASH("Cash"),
        CARD("Card"),
        BANK_TRANSFER("Bank Transfer"),
        OTHER("Other");

        private final String displayName;

        PaymentMethod(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Status {
        COMPLETED("Completed"),
        VOIDED("Voided");

        private final String displayName;

        Status(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public PaymentRecord {
        paymentId = requireText(paymentId, "Payment ID");
        feeId = requireText(feeId, "Fee ID");
        memberId = optionalText(memberId, "Member ID");
        memberName = optionalText(memberName, "Member name");
        if ((memberId == null) != (memberName == null)) {
            throw new IllegalArgumentException("Member ID and member name must both be provided or omitted.");
        }
        amount = Objects.requireNonNull(amount, "Payment amount must not be null.");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        paymentDate = Objects.requireNonNull(paymentDate, "Payment date must not be null.");
        paymentMethod = Objects.requireNonNull(paymentMethod, "Payment method must not be null.");
        recordingStaffId = requireText(recordingStaffId, "Recording staff ID");
        recordingStaffName = requireText(recordingStaffName, "Recording staff name");
        status = Objects.requireNonNull(status, "Payment status must not be null.");

        if (status == Status.COMPLETED) {
            if (voidReason != null || voidDate != null || voidingStaffId != null || voidingStaffName != null) {
                throw new IllegalArgumentException("Completed payments cannot contain void details.");
            }
        } else {
            voidReason = requireText(voidReason, "Void reason");
            voidDate = Objects.requireNonNull(voidDate, "Void date must not be null.");
            voidingStaffId = requireText(voidingStaffId, "Voiding staff ID");
            voidingStaffName = requireText(voidingStaffName, "Voiding staff name");
        }
    }

    public static PaymentRecord completed(String paymentId,
                                         Fee fee,
                                         LocalDate paymentDate,
                                         PaymentMethod paymentMethod,
                                         String recordingStaffId,
                                         String recordingStaffName) {
        Objects.requireNonNull(fee, "Fee must not be null.");
        return new PaymentRecord(
                paymentId,
                fee.getFeeId(),
                fee.getMemberId(),
                fee.getMemberName(),
                fee.getAmount(),
                paymentDate,
                paymentMethod,
                recordingStaffId,
                recordingStaffName,
                Status.COMPLETED,
                null,
                null,
                null,
                null);
    }

    public PaymentRecord voidPayment(String reason,
                                     LocalDateTime voidDate,
                                     String voidingStaffId,
                                     String voidingStaffName) {
        if (status != Status.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be voided.");
        }
        return new PaymentRecord(
                paymentId,
                feeId,
                memberId,
                memberName,
                amount,
                paymentDate,
                paymentMethod,
                recordingStaffId,
                recordingStaffName,
                Status.VOIDED,
                reason,
                voidDate,
                voidingStaffId,
                voidingStaffName);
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
