package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

import com.gym.app.models.Membership;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class RecordPaymentDialogController {

    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    private Label membershipIdLabel;

    @FXML
    private Label memberNameLabel;

    @FXML
    private Label membershipFeeLabel;

    @FXML
    private TextField amountField;

    @FXML
    private Label validationLabel;

    @FXML
    private Button confirmButton;

    private Membership membership;
    private String memberName;
    private BigDecimal displayedFee;
    private BigDecimal confirmedAmount;
    private boolean confirmed;

    public void setupForPayment(Membership selectedMembership, String selectedMemberName) {
        membership = Objects.requireNonNull(selectedMembership, "Membership must not be null.");
        memberName = Objects.requireNonNull(selectedMemberName, "Member name must not be null.");
        BigDecimal fee = Objects.requireNonNull(membership.getFee(), "Membership fee must not be null.");
        if (fee.signum() < 0) {
            throw new IllegalArgumentException("Membership fee must be non-negative.");
        }

        confirmedAmount = null;
        confirmed = false;
        displayedFee = fee;
        membershipIdLabel.setText(Integer.toString(membership.getMembershipId()));
        memberNameLabel.setText(memberName);
        membershipFeeLabel.setText(formatVnd(fee));
        amountField.setText(formatVnd(fee));
        validationLabel.setText("");
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
    }

    @FXML
    private void handleConfirmPayment() {
        if (membership == null || memberName == null || displayedFee == null) {
            validationLabel.setText("Membership payment information is unavailable.");
            validationLabel.setManaged(true);
            validationLabel.setVisible(true);
            return;
        }
        confirmedAmount = displayedFee;
        confirmed = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        confirmed = false;
        confirmedAmount = null;
        closeDialog();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public BigDecimal getConfirmedAmount() {
        return confirmedAmount;
    }

    private void closeDialog() {
        Stage stage = (Stage) confirmButton.getScene().getWindow();
        stage.close();
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
