package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;

import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.models.PaymentRecord;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.stage.Stage;
import javafx.util.StringConverter;

public class MembershipFormDialogController {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    @FXML private Label dialogTitleLabel;
    @FXML private Label dialogSubtitleLabel;
    @FXML private TextField membershipIdField;
    @FXML private ComboBox<Member> memberComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField feeField;
    @FXML private Label paymentSummaryLabel;
    @FXML private Label validationLabel;
    @FXML private Button saveButton;

    private ObservableList<Membership> memberships;
    private int nextPaymentId;
    private Membership resultMembership;
    private PaymentRecord resultPayment;
    private boolean saved;

    @FXML
    public void initialize() {
        StringConverter<LocalDate> dateConverter = createDateConverter();
        startDatePicker.setConverter(dateConverter);
        endDatePicker.setConverter(dateConverter);
        feeField.setTextFormatter(new TextFormatter<>(
                change -> isValidFeeInput(change.getControlNewText()) ? change : null));
        feeField.textProperty().addListener((obs, oldVal, newVal) -> updatePaymentSummary(newVal));
    }

    public void setupForCreate(ObservableList<Member> members,
                               ObservableList<Membership> sharedMemberships,
                               int nextMembershipId,
                               int nextPaymentId) {
        setup(members, sharedMemberships, nextMembershipId, nextPaymentId);
        dialogTitleLabel.setText("Create Membership");
        dialogSubtitleLabel.setText("Enter membership dates and fee, verify external payment, and save.");
        saveButton.setText("Payment received — Create Membership");
        memberComboBox.setDisable(false);
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now().plusMonths(1));
    }

    public void setupForRenew(Member member,
                              ObservableList<Member> members,
                              ObservableList<Membership> sharedMemberships,
                              int nextMembershipId,
                              int nextPaymentId) {
        setup(members, sharedMemberships, nextMembershipId, nextPaymentId);
        dialogTitleLabel.setText("Renew Membership");
        dialogSubtitleLabel.setText("Verify external renewal payment and create the new membership period.");
        saveButton.setText("Payment received — Renew Membership");
        memberComboBox.setValue(member);
        memberComboBox.setDisable(true);

        LocalDate suggestedStart = LocalDate.now();
        for (Membership membership : sharedMemberships) {
            if (membership.getMemberId() == member.getMemberId()
                    && membership.getEndDate().isAfter(suggestedStart)) {
                suggestedStart = membership.getEndDate().plusDays(1);
            }
        }
        startDatePicker.setValue(suggestedStart);
        endDatePicker.setValue(suggestedStart.plusMonths(1));
    }

    private void setup(ObservableList<Member> members,
                       ObservableList<Membership> sharedMemberships,
                       int nextMembershipId,
                       int nextPaymentId) {
        memberships = Objects.requireNonNull(sharedMemberships, "Membership data must not be null.");
        this.nextPaymentId = nextPaymentId;
        resultMembership = null;
        resultPayment = null;
        saved = false;
        membershipIdField.setText(Integer.toString(nextMembershipId));
        memberComboBox.setItems(members);
        memberComboBox.setButtonCell(new MemberListCell());
        memberComboBox.setCellFactory(list -> new MemberListCell());
        memberComboBox.setValue(null);
        feeField.setText("500000");
        updatePaymentSummary("500000");
        hideValidation();
    }

    @FXML
    private void handleSave() {
        Member member = memberComboBox.getValue();
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();

        if (member == null) {
            showValidation("Select a member.");
            memberComboBox.requestFocus();
            return;
        }
        if (startDate == null || endDate == null) {
            showValidation("Select both start and end dates.");
            return;
        }
        if (endDate.isBefore(startDate)) {
            showValidation("End date must not be before start date.");
            endDatePicker.requestFocus();
            return;
        }

        String feeText = feeField.getText() == null ? "" : feeField.getText().trim();
        if (feeText.isEmpty() || !isValidFeeInput(feeText)) {
            showValidation("Fee must be a non-negative whole number.");
            feeField.requestFocus();
            return;
        }

        BigDecimal fee;
        try {
            fee = new BigDecimal(feeText);
        } catch (NumberFormatException e) {
            showValidation("Fee must be a non-negative whole number.");
            feeField.requestFocus();
            return;
        }
        if (fee.signum() < 0) {
            showValidation("Fee must be a non-negative whole number.");
            feeField.requestFocus();
            return;
        }

        for (Membership existing : memberships) {
            if (existing.getMemberId() == member.getMemberId()
                    && !startDate.isAfter(existing.getEndDate())
                    && !existing.getStartDate().isAfter(endDate)) {
                showValidation("The membership period overlaps an existing membership, including a disabled one.");
                return;
            }
        }

        int createdMembershipId = Integer.parseInt(membershipIdField.getText());
        resultMembership = new Membership(
                createdMembershipId,
                member.getMemberId(),
                startDate,
                endDate,
                fee,
                true);
        resultPayment = new PaymentRecord(
                nextPaymentId,
                createdMembershipId,
                fee,
                LocalDateTime.now().withNano(0));
        saved = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        saved = false;
        resultMembership = null;
        resultPayment = null;
        closeDialog();
    }

    public boolean isSaved() {
        return saved;
    }

    public Membership getResultMembership() {
        return resultMembership;
    }

    public PaymentRecord getResultPayment() {
        return resultPayment;
    }

    private void updatePaymentSummary(String rawFee) {
        if (paymentSummaryLabel == null) {
            return;
        }
        String text = rawFee == null ? "" : rawFee.trim();
        if (text.isEmpty() || !isValidFeeInput(text)) {
            paymentSummaryLabel.setText("Amount to collect externally: -");
            return;
        }
        BigDecimal amount = new BigDecimal(text);
        String formatted = VND_FORMATTER.format(amount) + " VND";
        paymentSummaryLabel.setText(amount.signum() == 0
                ? "Amount to collect externally: 0 VND (a 0 VND payment record will be saved)"
                : "Amount to collect externally: " + formatted);
    }

    private void showValidation(String message) {
        validationLabel.setText(message);
        validationLabel.setManaged(true);
        validationLabel.setVisible(true);
    }

    private void hideValidation() {
        validationLabel.setText("");
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
    }

    private void closeDialog() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }

    static boolean isValidFeeInput(String numericText) {
        return numericText != null && numericText.matches("\\d*");
    }

    static StringConverter<LocalDate> createDateConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FORMATTER.format(date);
            }

            @Override
            public LocalDate fromString(String value) {
                String text = value == null ? "" : value.trim();
                return text.isEmpty() ? null : LocalDate.parse(text, DATE_FORMATTER);
            }
        };
    }

    private static class MemberListCell extends ListCell<Member> {
        @Override
        protected void updateItem(Member member, boolean empty) {
            super.updateItem(member, empty);
            setText(empty || member == null
                    ? null
                    : member.getMemberId() + " - " + member.getFullName());
        }
    }
}