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
import javafx.stage.Stage;

public class PaymentDetailsDialogController {

    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML
    private Label paymentIdLabel;

    @FXML
    private Label membershipIdLabel;

    @FXML
    private Label memberNameLabel;

    @FXML
    private Label amountLabel;

    @FXML
    private Label paidAtLabel;

    @FXML
    private Button closeButton;

    public void setPayment(PaymentRecord payment, String memberName) {
        Objects.requireNonNull(payment, "Payment must not be null.");
        if (memberName == null || memberName.isBlank()) {
            throw new IllegalArgumentException("Member name must not be null or blank.");
        }

        paymentIdLabel.setText(Integer.toString(payment.paymentId()));
        membershipIdLabel.setText(Integer.toString(payment.membershipId()));
        memberNameLabel.setText(memberName);
        amountLabel.setText(formatVnd(payment.amount()));
        paidAtLabel.setText(DATE_TIME_FORMATTER.format(payment.paidAt()));
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
