package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;

import com.gym.app.models.Member;
import com.gym.app.models.Membership;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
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

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final NumberFormat VND_FORMATTER = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final String MEMBER_SEARCH_PROMPT = "Search by Member ID, name, phone, or email...";

    @FXML
    private Label dialogTitleLabel;
    @FXML
    private Label dialogSubtitleLabel;
    @FXML
    private TextField membershipIdField;
    @FXML
    private TextField memberSearchField;
    @FXML
    private ComboBox<Member> memberComboBox;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private TextField feeField;
    @FXML
    private Label paymentSummaryLabel;
    @FXML
    private Label validationLabel;
    @FXML
    private Button saveButton;

    private FilteredList<Member> filteredMembers;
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
        feeField.textProperty().addListener((obs, oldVal, newVal) -> updatePaymentSummary(newVal));

        // Filter memberComboBox instantaneously as the user types in memberSearchField
        if (memberSearchField != null) {
            memberSearchField.setPromptText(MEMBER_SEARCH_PROMPT);
            memberSearchField.textProperty().addListener(
                    (obs, oldQuery, newQuery) -> applyMemberFilter(newQuery));
        }
    }

    public void setupForCreate(ObservableList<Member> members,
            ObservableList<Membership> sharedMemberships) {
        setup(members, sharedMemberships);
        dialogTitleLabel.setText("Create Membership");
        dialogSubtitleLabel.setText("Enter membership dates and fee, verify external payment, and save.");
        saveButton.setText("Payment received — Create Membership");
        setMemberSearchEnabled(true);
        memberComboBox.setDisable(false);
        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now().plusMonths(1));
    }

    public void setupForRenew(Member member,
            ObservableList<Member> members,
            ObservableList<Membership> sharedMemberships) {
        setup(members, sharedMemberships);
        dialogTitleLabel.setText("Renew Membership");
        dialogSubtitleLabel.setText("Verify external renewal payment and create the new membership period.");
        saveButton.setText("Payment received — Renew Membership");
        // Keep the member search field hidden and disabled when renewing a locked
        // member
        setMemberSearchEnabled(false);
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
            ObservableList<Membership> sharedMemberships) {
        ObservableList<Member> sourceMembers = Objects.requireNonNull(members, "Member data must not be null.");
        memberships = Objects.requireNonNull(sharedMemberships, "Membership data must not be null.");
        resultMembership = null;
        saved = false;
        membershipIdField.setText("Assigned when saved");
        membershipIdField.setDisable(true);

        // Wrap shared members in a FilteredList backing memberComboBox
        filteredMembers = new FilteredList<>(sourceMembers, member -> true);
        memberComboBox.setItems(filteredMembers);
        memberComboBox.setButtonCell(new MemberListCell());
        memberComboBox.setCellFactory(list -> new MemberListCell());
        memberComboBox.setValue(null);
        memberComboBox.setPromptText("Select a member");
        if (memberSearchField != null) {
            memberSearchField.setPromptText(MEMBER_SEARCH_PROMPT);
            memberSearchField.clear();
        }

        feeField.setText("500000");
        updatePaymentSummary("500000");
        hideValidation();
    }

    private void setMemberSearchEnabled(boolean enabled) {
        if (memberSearchField == null) {
            return;
        }
        memberSearchField.clear();
        memberSearchField.setDisable(!enabled);
        memberSearchField.setVisible(enabled);
        memberSearchField.setManaged(enabled);
    }

    private void applyMemberFilter(String rawQuery) {
        if (filteredMembers == null || (memberSearchField != null && memberSearchField.isDisabled())) {
            return;
        }

        String normalizedQuery = rawQuery == null
                ? ""
                : rawQuery.trim().toLowerCase(Locale.ROOT);

        filteredMembers.setPredicate(member -> matchesMemberSearch(member, normalizedQuery));

        // Clear selection if the previously chosen member no longer matches the active
        // filter
        Member currentSelection = memberComboBox.getValue();
        if (currentSelection != null && !filteredMembers.contains(currentSelection)) {
            memberComboBox.setValue(null);
        }

        memberComboBox.setPromptText(
                filteredMembers.isEmpty() ? "No matching members" : "Select a member");
    }

    static boolean matchesMemberSearch(Member member, String rawQuery) {
        if (member == null) {
            return false;
        }
        String normalizedQuery = rawQuery == null
                ? ""
                : rawQuery.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery.isEmpty()) {
            return true;
        }
        return Integer.toString(member.getMemberId()).contains(normalizedQuery)
                || containsIgnoreCase(member.getFullName(), normalizedQuery)
                || containsIgnoreCase(member.getPhone(), normalizedQuery)
                || containsIgnoreCase(member.getEmail(), normalizedQuery);
    }

    private static boolean containsIgnoreCase(String value, String normalizedQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery);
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
                0,
                member.getMemberId(),
                startDate,
                endDate,
                fee,
                true);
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
            if (empty || member == null) {
                setText(null);
            } else {
                String phone = member.getPhone();
                String phoneSuffix = (phone == null || phone.isBlank()) ? "" : " (" + phone.trim() + ")";
                setText(member.getMemberId() + " - " + member.getFullName() + phoneSuffix);
            }
        }
    }
}