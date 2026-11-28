package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

import com.gym.app.models.PaymentRecord;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class PaymentDetailsDialogController {

    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML
    private Label overviewPaymentIdLabel;

    @FXML
    private Label overviewPaymentStatusLabel;

    @FXML
    private Label paymentIdLabel;

    @FXML
    private Label feeIdLabel;

    @FXML
    private Label memberNameLabel;

    @FXML
    private Label memberIdLabel;

    @FXML
    private Label amountLabel;

    @FXML
    private Label paymentMethodLabel;

    @FXML
    private Label paymentDateLabel;

    @FXML
    private Label recordedByLabel;

    @FXML
    private Label recordingStaffIdLabel;

    @FXML
    private Label paymentStatusLabel;

    @FXML
    private VBox voidInformationSection;

    @FXML
    private Label voidReasonLabel;

    @FXML
    private Label voidDateLabel;

    @FXML
    private Label voidingStaffNameLabel;

    @FXML
    private Label voidingStaffIdLabel;

    @FXML
    private Button closeButton;

    public void setPayment(PaymentRecord payment) {
        Objects.requireNonNull(payment, "Payment record must not be null.");

        String status = payment.status().getDisplayName();
        String statusStyle = paymentStatusStyle(payment.status());
        overviewPaymentIdLabel.setText(payment.paymentId());
        overviewPaymentStatusLabel.setText(status);
        overviewPaymentStatusLabel.getStyleClass().setAll(statusStyle);

        paymentIdLabel.setText(payment.paymentId());
        feeIdLabel.setText(payment.feeId());
        memberNameLabel.setText(displayOrDash(payment.memberName()));
        memberIdLabel.setText(displayOrDash(payment.memberId()));
        amountLabel.setText(formatVnd(payment.amount()));
        paymentMethodLabel.setText(payment.paymentMethod().getDisplayName());
        paymentDateLabel.setText(DATE_FORMATTER.format(payment.paymentDate()));
        recordedByLabel.setText(payment.recordingStaffName());
        recordingStaffIdLabel.setText(payment.recordingStaffId());
        paymentStatusLabel.setText(status);
        paymentStatusLabel.getStyleClass().setAll(statusStyle);

        boolean isVoided = payment.status() == PaymentRecord.Status.VOIDED;
        voidInformationSection.setManaged(isVoided);
        voidInformationSection.setVisible(isVoided);
        if (isVoided) {
            voidReasonLabel.setText(payment.voidReason());
            voidDateLabel.setText(DATE_TIME_FORMATTER.format(payment.voidDate()));
            voidingStaffNameLabel.setText(payment.voidingStaffName());
            voidingStaffIdLabel.setText(payment.voidingStaffId());
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }

    private static String paymentStatusStyle(PaymentRecord.Status status) {
        return switch (status) {
            case COMPLETED -> "badge-active";
            case VOIDED -> "badge-inactive";
        };
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }

    private static String displayOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
