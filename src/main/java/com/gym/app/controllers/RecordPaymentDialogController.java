package com.gym.app.controllers;

import java.time.LocalDate;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.models.Fee;
import com.gym.app.models.PaymentRecord;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class RecordPaymentDialogController {

    private static final Logger LOGGER = Logger.getLogger(RecordPaymentDialogController.class.getName());
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    private Label feeIdLabel;

    @FXML
    private Label memberNameLabel;

    @FXML
    private Label feeCategoryLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private Label feeAmountLabel;

    @FXML
    private TextField amountField;

    @FXML
    private ComboBox<PaymentRecord.PaymentMethod> paymentMethodComboBox;

    @FXML
    private DatePicker paymentDatePicker;

    @FXML
    private TextField recordedByField;

    @FXML
    private Label validationLabel;

    @FXML
    private Button confirmButton;

    private Fee fee;
    private ObservableList<PaymentRecord> paymentRecords;
    private String recordingStaffId;
    private String recordingStaffName;
    private PaymentRecord resultPayment;
    private boolean saved;

    @FXML
    public void initialize() {
        paymentMethodComboBox.getItems().setAll(PaymentRecord.PaymentMethod.values());
        paymentMethodComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(PaymentRecord.PaymentMethod method, boolean empty) {
                super.updateItem(method, empty);
                setText(empty || method == null ? null : method.getDisplayName());
            }
        });
        paymentMethodComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(PaymentRecord.PaymentMethod method, boolean empty) {
                super.updateItem(method, empty);
                setText(empty || method == null ? null : method.getDisplayName());
            }
        });
        paymentDatePicker.setValue(LocalDate.now());
    }

    public void setupForPayment(Fee selectedFee,
                               ObservableList<PaymentRecord> sharedPaymentRecords,
                               String staffId,
                               String staffName) {
        fee = Objects.requireNonNull(selectedFee, "Fee must not be null.");
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment records must not be null.");
        recordingStaffId = requireText(staffId, "Recording staff ID");
        recordingStaffName = requireText(staffName, "Recording staff name");
        if (!isPayable(fee) || hasCompletedPayment(fee)) {
            throw new IllegalStateException("Only unpaid or overdue fees without a completed payment can be paid.");
        }

        resultPayment = null;
        saved = false;
        feeIdLabel.setText(fee.getFeeId());
        memberNameLabel.setText(displayOrDash(fee.getMemberName()));
        feeCategoryLabel.setText(fee.getCategory().getDisplayName());
        descriptionLabel.setText(fee.getDescription());
        feeAmountLabel.setText(formatVnd(fee.getAmount()));
        amountField.setText(formatVnd(fee.getAmount()));
        paymentMethodComboBox.setValue(null);
        paymentDatePicker.setValue(LocalDate.now());
        recordedByField.setText(recordingStaffName + " (" + recordingStaffId + ")");
        validationLabel.setText("");
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
    }

    @FXML
    private void handleConfirmPayment() {
        if (fee == null || paymentRecords == null) {
            showValidation("Payment information is unavailable.");
            return;
        }
        if (!isPayable(fee)) {
            showValidation("This fee is no longer Unpaid or Overdue and cannot be paid.");
            return;
        }
        if (hasCompletedPayment(fee)) {
            showValidation("This fee already has a Completed payment and cannot be paid again.");
            return;
        }

        PaymentRecord.PaymentMethod paymentMethod = paymentMethodComboBox.getValue();
        if (paymentMethod == null) {
            showValidation("Select a payment method.");
            paymentMethodComboBox.requestFocus();
            return;
        }

        LocalDate paymentDate = paymentDatePicker.getValue();
        if (paymentDate == null) {
            showValidation("Select a valid payment date.");
            paymentDatePicker.requestFocus();
            return;
        }

        PaymentRecord payment;
        try {
            payment = PaymentRecord.completed(
                    generateNextPaymentId(),
                    fee,
                    paymentDate,
                    paymentMethod,
                    recordingStaffId,
                    recordingStaffName);
        } catch (IllegalArgumentException | NullPointerException e) {
            showValidation("Unable to prepare the payment: " + e.getMessage());
            return;
        }

        Fee.Status originalFeeStatus = fee.getStatus();
        try {
            fee.markPaid();
            paymentRecords.add(payment);
        } catch (RuntimeException e) {
            rollbackPayment(payment, originalFeeStatus, e);
            LOGGER.log(Level.SEVERE, "Failed to record payment for fee " + fee.getFeeId() + ".", e);
            showValidation("Payment could not be recorded. " + errorDetails(e));
            return;
        }

        resultPayment = payment;
        saved = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        saved = false;
        resultPayment = null;
        closeDialog();
    }

    public boolean isSaved() {
        return saved;
    }

    public PaymentRecord getResultPayment() {
        return resultPayment;
    }

    private void rollbackPayment(PaymentRecord payment,
                                 Fee.Status originalFeeStatus,
                                 RuntimeException failure) {
        try {
            paymentRecords.remove(payment);
        } catch (RuntimeException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }

        if (fee.getStatus() == Fee.Status.PAID) {
            try {
                fee.restoreStatusAfterPaymentFailure(originalFeeStatus);
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }

    private String generateNextPaymentId() {
        int maxNumber = 1000;
        for (PaymentRecord payment : paymentRecords) {
            String id = payment.paymentId();
            if (id != null && id.startsWith("PAY-")) {
                try {
                    maxNumber = Math.max(maxNumber, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                    // Ignore non-numeric suffixes.
                }
            }
        }
        return "PAY-" + (maxNumber + 1);
    }

    private boolean hasCompletedPayment(Fee candidate) {
        return paymentRecords.stream()
                .anyMatch(payment -> payment.feeId().equals(candidate.getFeeId())
                        && payment.status() == PaymentRecord.Status.COMPLETED);
    }

    private boolean isPayable(Fee candidate) {
        return candidate.getStatus() == Fee.Status.UNPAID || candidate.getStatus() == Fee.Status.OVERDUE;
    }

    private void showValidation(String message) {
        validationLabel.setText(message);
        validationLabel.setManaged(true);
        validationLabel.setVisible(true);
    }

    private void closeDialog() {
        Stage stage = (Stage) confirmButton.getScene().getWindow();
        stage.close();
    }

    private static String formatVnd(java.math.BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }

    private static String displayOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }

    private static String errorDetails(RuntimeException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "Please try again." : message;
    }
}
