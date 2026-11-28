package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.models.PaymentRecord;
import com.gym.app.utils.SessionContext;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class VoidPaymentDialogController {

    private static final Logger LOGGER = Logger.getLogger(VoidPaymentDialogController.class.getName());
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML
    private Label paymentIdLabel;

    @FXML
    private Label feeIdLabel;

    @FXML
    private Label memberNameLabel;

    @FXML
    private Label amountLabel;

    @FXML
    private Label paymentMethodLabel;

    @FXML
    private Label paymentDateLabel;

    @FXML
    private Label paymentStatusLabel;

    @FXML
    private TextArea voidReasonArea;

    @FXML
    private TextField recordedByField;

    @FXML
    private Label voidDateLabel;

    @FXML
    private Label validationLabel;

    @FXML
    private Button confirmButton;

    private PaymentRecord selectedPayment;
    private ObservableList<PaymentRecord> paymentRecords;
    private PaymentRecord voidedPayment;
    private boolean voided;

    public void setupForVoid(PaymentRecord payment,
                             ObservableList<PaymentRecord> sharedPaymentRecords) {
        selectedPayment = Objects.requireNonNull(payment, "Payment record must not be null.");
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment records must not be null.");
        if (selectedPayment.status() != PaymentRecord.Status.COMPLETED) {
            throw new IllegalStateException("Only Completed payments can be voided.");
        }

        String staffId = requireSessionValue(SessionContext.getCurrentUserId(), "staff ID");
        String staffName = requireSessionValue(SessionContext.getCurrentDisplayName(), "staff name");

        paymentIdLabel.setText(selectedPayment.paymentId());
        feeIdLabel.setText(selectedPayment.feeId());
        memberNameLabel.setText(displayOrDash(selectedPayment.memberName()));
        amountLabel.setText(formatVnd(selectedPayment.amount()));
        paymentMethodLabel.setText(selectedPayment.paymentMethod().getDisplayName());
        paymentDateLabel.setText(DATE_FORMATTER.format(selectedPayment.paymentDate()));
        paymentStatusLabel.setText(selectedPayment.status().getDisplayName());
        paymentStatusLabel.getStyleClass().setAll("badge-active");
        voidReasonArea.clear();
        recordedByField.setText(staffName + " (" + staffId + ")");
        voidDateLabel.setText(DATE_TIME_FORMATTER.format(LocalDateTime.now()));
        validationLabel.setText("");
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
        voidedPayment = null;
        voided = false;
    }

    @FXML
    private void handleConfirmVoid() {
        if (selectedPayment == null || paymentRecords == null) {
            showValidation("Payment information is unavailable.");
            return;
        }
        if (selectedPayment.status() != PaymentRecord.Status.COMPLETED) {
            showValidation("Only Completed payments can be voided.");
            return;
        }

        String reason = voidReasonArea.getText() == null ? "" : voidReasonArea.getText().trim();
        if (reason.isEmpty()) {
            showValidation("Enter a reason for voiding this payment.");
            voidReasonArea.requestFocus();
            return;
        }

        String staffId;
        String staffName;
        try {
            staffId = requireSessionValue(SessionContext.getCurrentUserId(), "staff ID");
            staffName = requireSessionValue(SessionContext.getCurrentDisplayName(), "staff name");
        } catch (IllegalStateException e) {
            showValidation(e.getMessage());
            return;
        }

        int paymentIndex = findPaymentIndex(selectedPayment.paymentId());
        if (paymentIndex < 0) {
            showValidation("This payment is no longer available in Payment History.");
            return;
        }
        PaymentRecord currentPayment = paymentRecords.get(paymentIndex);
        if (currentPayment.status() != PaymentRecord.Status.COMPLETED) {
            showValidation("This payment is already Voided and cannot be voided again.");
            return;
        }

        LocalDateTime voidDate = LocalDateTime.now();
        PaymentRecord replacement;
        try {
            replacement = currentPayment.voidPayment(reason, voidDate, staffId, staffName);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showValidation("The payment could not be prepared for voiding: " + errorDetails(e));
            return;
        }

        try {
            paymentRecords.set(paymentIndex, replacement);
        } catch (RuntimeException e) {
            rollbackVoid(currentPayment, e);
            LOGGER.log(Level.SEVERE, "Failed to void payment " + currentPayment.paymentId() + ".", e);
            showValidation("The payment could not be voided. " + errorDetails(e));
            return;
        }

        voidDateLabel.setText(DATE_TIME_FORMATTER.format(voidDate));
        voidedPayment = replacement;
        voided = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        voided = false;
        voidedPayment = null;
        closeDialog();
    }

    public boolean isVoided() {
        return voided;
    }

    public PaymentRecord getVoidedPayment() {
        return voidedPayment;
    }

    private void rollbackVoid(PaymentRecord originalPayment, RuntimeException failure) {
        int index = findPaymentIndex(originalPayment.paymentId());
        if (index >= 0 && paymentRecords.get(index).status() == PaymentRecord.Status.VOIDED) {
            try {
                paymentRecords.set(index, originalPayment);
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }

    private int findPaymentIndex(String paymentId) {
        for (int index = 0; index < paymentRecords.size(); index++) {
            if (paymentRecords.get(index).paymentId().equals(paymentId)) {
                return index;
            }
        }
        return -1;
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

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }

    private static String displayOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String requireSessionValue(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("The current user session does not provide a valid " + fieldName + ".");
        }
        return value.trim();
    }

    private static String errorDetails(RuntimeException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "Please try again." : message;
    }
}
