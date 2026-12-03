package com.gym.app.controllers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Objects;

import com.gym.app.models.Member;
import com.gym.app.models.Membership;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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

    @FXML private Label dialogTitleLabel;
    @FXML private Label dialogSubtitleLabel;
    @FXML private TextField membershipIdField;
    @FXML private ComboBox<Member> memberComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField feeField;
    @FXML private CheckBox enabledCheckBox;
    @FXML private Label validationLabel;
    @FXML private Button saveButton;

    private ObservableList<Membership> memberships;
    private Membership resultMembership;
    private boolean saved;

    @FXML
    public void initialize() {
        StringConverter<LocalDate> dateConverter = createDateConverter();
        startDatePicker.setConverter(dateConverter);
        endDatePicker.setConverter(dateConverter);
        feeField.setTextFormatter(new TextFormatter<>(
                change -> isValidFeeInput(change.getControlNewText()) ? change : null));
    }

    public void setupForCreate(ObservableList<Member> members,
                               ObservableList<Membership> sharedMemberships,
                               int nextMembershipId) {
        setup(members, sharedMemberships, nextMembershipId);
        dialogTitleLabel.setText("Create Membership");
        dialogSubtitleLabel.setText("Create a membership for a member.");
        saveButton.setText("Create Membership");
        memberComboBox.setDisable(false);
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now().plusMonths(1));
    }

    public void setupForRenew(Member member,
                              ObservableList<Member> members,
                              ObservableList<Membership> sharedMemberships,
                              int nextMembershipId) {
        setup(members, sharedMemberships, nextMembershipId);
        dialogTitleLabel.setText("Renew Membership");
        dialogSubtitleLabel.setText("Create a new membership record for the selected member.");
        saveButton.setText("Renew Membership");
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
                       int nextMembershipId) {
        memberships = Objects.requireNonNull(sharedMemberships, "Membership data must not be null.");
        resultMembership = null;
        saved = false;
        membershipIdField.setText(Integer.toString(nextMembershipId));
        memberComboBox.setItems(members);
        memberComboBox.setButtonCell(new MemberListCell());
        memberComboBox.setCellFactory(list -> new MemberListCell());
        memberComboBox.setValue(null);
        feeField.setText("0");
        enabledCheckBox.setSelected(true);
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

        resultMembership = new Membership(
                Integer.parseInt(membershipIdField.getText()),
                member.getMemberId(),
                startDate,
                endDate,
                fee,
                enabledCheckBox.isSelected());
        saved = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        saved = false;
        resultMembership = null;
        closeDialog();
    }

    public boolean isSaved() {
        return saved;
    }

    public Membership getResultMembership() {
        return resultMembership;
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
