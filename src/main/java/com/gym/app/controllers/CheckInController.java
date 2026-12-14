package com.gym.app.controllers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.gym.app.models.CheckInRecord;
import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.services.CheckInService;
import com.gym.app.utils.SearchText;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class CheckInController {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML
    private TextField searchField;

    @FXML
    private Label feedbackBanner;

    @FXML
    private VBox matchSelectionBox;

    @FXML
    private Label matchCountLabel;

    @FXML
    private ComboBox<Member> matchSelectionComboBox;

    @FXML
    private Label emptyMemberLabel;

    @FXML
    private VBox memberInfoBox;

    @FXML
    private Label infoIdLabel;

    @FXML
    private Label infoNameLabel;

    @FXML
    private Label infoPhoneLabel;

    @FXML
    private Label infoMembershipIdLabel;

    @FXML
    private Label infoStatusBadge;

    @FXML
    private Label infoStartDateLabel;

    @FXML
    private Label infoEndDateLabel;

    @FXML
    private Button checkInButton;

    @FXML
    private Label historyCountLabel;

    @FXML
    private TableView<CheckInRecord> historyTable;

    @FXML
    private TableColumn<CheckInRecord, Integer> historyAttendanceIdColumn;

    @FXML
    private TableColumn<CheckInRecord, Integer> historyMembershipIdColumn;

    @FXML
    private TableColumn<CheckInRecord, String> historyMemberNameColumn;

    @FXML
    private TableColumn<CheckInRecord, LocalDateTime> historyTimeColumn;

    private ObservableList<Member> members = FXCollections.observableArrayList();
    private ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private ObservableList<CheckInRecord> checkInRecords = FXCollections.observableArrayList();
    private CheckInService checkInService;
    private Member currentMember;
    private Membership selectedMembership;
    private boolean updatingMatchSelection;

    @FXML
    public void initialize() {
        setupHistoryTable();
        setupMatchSelectionControl();
        historyTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    public void setSharedData(ObservableList<Member> sharedMembers,
            ObservableList<Membership> sharedMemberships,
            ObservableList<CheckInRecord> sharedCheckInRecords,
            CheckInService sharedCheckInService) {
        members = Objects.requireNonNull(sharedMembers, "Shared member data must not be null.");
        memberships = Objects.requireNonNull(sharedMemberships, "Shared membership data must not be null.");
        checkInRecords = Objects.requireNonNull(sharedCheckInRecords, "Shared attendance data must not be null.");
        checkInService = Objects.requireNonNull(
                sharedCheckInService, "Check-in service must not be null.");
        bindHistoryTable();
    }

    private void setupMatchSelectionControl() {
        if (matchSelectionComboBox == null) {
            return;
        }
        matchSelectionComboBox.setButtonCell(new MemberMatchListCell());
        matchSelectionComboBox.setCellFactory(list -> new MemberMatchListCell());
        matchSelectionComboBox.valueProperty().addListener((obs, oldMember, selectedMember) -> {
            if (!updatingMatchSelection && selectedMember != null) {
                selectMemberForCheckIn(selectedMember);
            }
        });
    }

    private void setupHistoryTable() {
        historyAttendanceIdColumn
                .setCellValueFactory(cellData -> cellData.getValue().attendanceIdProperty().asObject());
        historyMembershipIdColumn
                .setCellValueFactory(cellData -> cellData.getValue().membershipIdProperty().asObject());
        historyMemberNameColumn.setCellValueFactory(cellData -> resolveMemberNameProperty(cellData.getValue()));
        historyTimeColumn
                .setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().getCheckinAt()));
        historyTimeColumn.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem(LocalDateTime checkinAt, boolean empty) {
                super.updateItem(checkinAt, empty);
                setText(empty || checkinAt == null
                        ? null
                        : DATE_TIME_FORMATTER.format(checkinAt));
            }
        });
    }

    private void bindHistoryTable() {
        historyTable.setItems(checkInRecords);
        updateHistoryCount();
    }

    @FXML
    private void handleSearch() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim();

        if (query.isEmpty()) {
            clearMatchSelection();
            clearMemberDisplay();
            showBanner("Enter a Member ID, full name, phone number, or email to search.", "banner-warning");
            return;
        }

        List<Member> matches = findMatchingMembers(query);
        if (matches.isEmpty()) {
            clearMatchSelection();
            clearMemberDisplay();
            showBanner("Member Not Found: No member matched \"" + query + "\".", "banner-error");
            return;
        }

        if (matches.size() == 1) {
            clearMatchSelection();
            selectMemberForCheckIn(matches.get(0));
            return;
        }

        // Multiple matches: display match-selection control so staff can choose the
        // right member
        clearMemberDisplay();
        displayMatchSelection(matches, query);
    }

    @FXML
    private void handleClear() {
        searchField.clear();
        clearMatchSelection();
        clearMemberDisplay();
        hideBanner();
    }

    @FXML
    private void handleRecordCheckIn() {
        if (!validateMembershipForCheckIn(currentMember, LocalDate.now())) {
            return;
        }

        try {
            CheckInRecord record = DatabaseModelMapper.toUi(
                    checkInService.checkIn(selectedMembership.getMembershipId()));
            checkInRecords.add(0, record);
            historyTable.getSelectionModel().select(record);
            historyTable.scrollTo(0);
            historyTable.refresh();
            updateHistoryCount();
            checkInButton.setDisable(true);
            showBanner(
                    "Check-in recorded for " + currentMember.getFullName()
                            + " (" + currentMember.getMemberId() + ") at "
                            + DATE_TIME_FORMATTER.format(record.getCheckinAt()) + ".",
                    "banner-success");
        } catch (SQLException | RuntimeException e) {
            showBanner("Unable to record check-in: " + e.getMessage(), "banner-error");
        }
    }

    private List<Member> findMatchingMembers(String rawQuery) {
        String trimmedQuery = rawQuery == null ? "" : rawQuery.trim();
        if (trimmedQuery.isEmpty()) {
            return List.of();
        }

        Integer exactMemberId = tryParsePositiveInt(trimmedQuery);
        String normalizedQuery = SearchText.normalize(trimmedQuery);

        List<Member> exactIdMatches = new ArrayList<>();
        List<Member> substringMatches = new ArrayList<>();
        Set<Integer> seenMemberIds = new HashSet<>();

        for (Member member : members) {
            if (member == null || !seenMemberIds.add(member.getMemberId())) {
                continue;
            }

            boolean matchesExactId = exactMemberId != null && member.getMemberId() == exactMemberId;
            boolean matchesText = containsIgnoreCase(member.getFullName(), normalizedQuery)
                    || containsIgnoreCase(member.getPhone(), normalizedQuery)
                    || containsIgnoreCase(member.getEmail(), normalizedQuery);

            if (matchesExactId) {
                exactIdMatches.add(member);
            } else if (matchesText) {
                substringMatches.add(member);
            }
        }

        List<Member> combined = new ArrayList<>(exactIdMatches.size() + substringMatches.size());
        combined.addAll(exactIdMatches);
        combined.addAll(substringMatches);
        return combined;
    }

    private void selectMemberForCheckIn(Member member) {
        if (member == null) {
            return;
        }
        currentMember = member;
        displayMemberDetails(member);
        validateMembershipForCheckIn(member, LocalDate.now());
    }

    private void displayMatchSelection(List<Member> matches, String query) {
        if (matchSelectionBox == null || matchSelectionComboBox == null) {
            // Fallback if FXML match selector is absent: select first match safely
            selectMemberForCheckIn(matches.get(0));
            return;
        }

        updatingMatchSelection = true;
        try {
            matchSelectionComboBox.getItems().setAll(matches);
            matchSelectionComboBox.getSelectionModel().clearSelection();
            matchSelectionComboBox.setValue(null);
        } finally {
            updatingMatchSelection = false;
        }

        if (matchCountLabel != null) {
            matchCountLabel.setText("MULTIPLE MATCHES (" + matches.size() + ") — SELECT A MEMBER");
        }
        matchSelectionBox.setManaged(true);
        matchSelectionBox.setVisible(true);

        showBanner(
                "Found " + matches.size() + " members matching \"" + query
                        + "\". Select the member from the dropdown to verify eligibility.",
                "banner-info");

        matchSelectionComboBox.requestFocus();
        if (matchSelectionComboBox.getScene() != null
                && matchSelectionComboBox.getScene().getWindow() != null) {
            matchSelectionComboBox.show();
        }
    }

    private void clearMatchSelection() {
        if (matchSelectionComboBox != null) {
            updatingMatchSelection = true;
            try {
                matchSelectionComboBox.getSelectionModel().clearSelection();
                matchSelectionComboBox.setValue(null);
                matchSelectionComboBox.getItems().clear();
            } finally {
                updatingMatchSelection = false;
            }
        }
        if (matchSelectionBox != null) {
            matchSelectionBox.setManaged(false);
            matchSelectionBox.setVisible(false);
        }
    }

    private static Integer tryParsePositiveInt(String text) {
        try {
            int parsed = Integer.parseInt(text);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static boolean containsIgnoreCase(String value, String normalizedQuery) {
        return SearchText.contains(value, normalizedQuery);
    }

    private void displayMemberDetails(Member member) {
        emptyMemberLabel.setManaged(false);
        emptyMemberLabel.setVisible(false);

        memberInfoBox.setManaged(true);
        memberInfoBox.setVisible(true);

        infoIdLabel.setText(Integer.toString(member.getMemberId()));
        infoNameLabel.setText(member.getFullName());
        infoPhoneLabel.setText(member.getPhone());
    }

    private void clearMemberDisplay() {
        currentMember = null;
        selectedMembership = null;
        emptyMemberLabel.setManaged(true);
        emptyMemberLabel.setVisible(true);

        memberInfoBox.setManaged(false);
        memberInfoBox.setVisible(false);
        infoIdLabel.setText("-");
        infoNameLabel.setText("-");
        infoPhoneLabel.setText("-");
        displayMembershipDetails(null);
        checkInButton.setDisable(true);
    }

    private boolean validateMembershipForCheckIn(Member member, LocalDate checkinDate) {
        checkInButton.setDisable(true);
        if (member == null) {
            showBanner("Search for a member before check-in.", "banner-warning");
            return false;
        }

        selectedMembership = findRelevantMembership(member.getMemberId());
        displayMembershipDetails(selectedMembership);

        if (selectedMembership == null) {
            showBanner("No membership found. Check-in is not allowed.", "banner-warning");
            return false;
        }

        String status = selectedMembership.getDerivedStatus();
        if (!"Active".equalsIgnoreCase(status)) {
            if ("Expired".equalsIgnoreCase(status)) {
                showBanner("Check-in not allowed because membership has expired.", "banner-warning");
            } else {
                showBanner("Check-in not allowed because membership is inactive.", "banner-warning");
            }
            return false;
        }

        if (hasCheckedInToday(member.getMemberId(), checkinDate)) {
            showBanner("This member has already checked in today.", "banner-warning");
            return false;
        }

        checkInButton.setDisable(false);
        showBanner("Active membership: eligible to check in.", "banner-info");
        return true;
    }

    private Membership findRelevantMembership(int memberId) {
        Membership activeMembership = null;
        Membership mostRecentMembership = null;
        for (Membership membership : memberships) {
            if (membership.getMemberId() != memberId) {
                continue;
            }
            if (mostRecentMembership == null
                    || membership.getEndDate().isAfter(mostRecentMembership.getEndDate())) {
                mostRecentMembership = membership;
            }
            if ("Active".equalsIgnoreCase(membership.getDerivedStatus())
                    && (activeMembership == null
                            || membership.getEndDate().isAfter(activeMembership.getEndDate()))) {
                activeMembership = membership;
            }
        }
        return activeMembership != null ? activeMembership : mostRecentMembership;
    }

    private void displayMembershipDetails(Membership membership) {
        if (membership == null) {
            infoMembershipIdLabel.setText("-");
            infoStartDateLabel.setText("-");
            infoEndDateLabel.setText("-");
            infoStatusBadge.setText("No membership found");
            applyStatusBadgeStyle(infoStatusBadge, "No membership found");
            return;
        }

        infoMembershipIdLabel.setText(Integer.toString(membership.getMembershipId()));
        infoStartDateLabel.setText(DATE_FORMATTER.format(membership.getStartDate()));
        infoEndDateLabel.setText(DATE_FORMATTER.format(membership.getEndDate()));
        String status = membership.getDerivedStatus();
        infoStatusBadge.setText(status);
        applyStatusBadgeStyle(infoStatusBadge, status);
    }

    private boolean hasCheckedInToday(int memberId, LocalDate today) {
        for (CheckInRecord record : checkInRecords) {
            Membership membership = findMembershipById(record.getMembershipId());
            if (membership != null
                    && membership.getMemberId() == memberId
                    && record.getCheckinAt().toLocalDate().equals(today)) {
                return true;
            }
        }
        return false;
    }

    private ObservableValue<String> resolveMemberNameProperty(CheckInRecord record) {
        Membership membership = findMembershipById(record.getMembershipId());
        if (membership == null) {
            return new ReadOnlyStringWrapper("Unknown member");
        }
        Member member = findMemberById(membership.getMemberId());
        return member == null
                ? new ReadOnlyStringWrapper("Unknown member")
                : member.fullNameProperty();
    }

    private Membership findMembershipById(int membershipId) {
        for (Membership membership : memberships) {
            if (membership.getMembershipId() == membershipId) {
                return membership;
            }
        }
        return null;
    }

    private Member findMemberById(int memberId) {
        for (Member member : members) {
            if (member.getMemberId() == memberId) {
                return member;
            }
        }
        return null;
    }

    private void applyStatusBadgeStyle(Label label, String status) {
        String normalized = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "active" -> label.getStyleClass().setAll("badge-active");
            case "expired" -> label.getStyleClass().setAll("badge-expired");
            case "inactive" -> label.getStyleClass().setAll("badge-inactive");
            default -> label.getStyleClass().setAll("badge-neutral");
        }
    }

    private void updateHistoryCount() {
        int count = checkInRecords.size();
        historyCountLabel.setText(count + (count == 1 ? " record" : " records"));
    }

    private void showBanner(String message, String styleClass) {
        feedbackBanner.setText(message);
        feedbackBanner.getStyleClass().setAll(styleClass);
        feedbackBanner.setManaged(true);
        feedbackBanner.setVisible(true);
    }

    private void hideBanner() {
        feedbackBanner.setText("");
        feedbackBanner.setManaged(false);
        feedbackBanner.setVisible(false);
    }

    private static class MemberMatchListCell extends ListCell<Member> {
        @Override
        protected void updateItem(Member member, boolean empty) {
            super.updateItem(member, empty);
            if (empty || member == null) {
                setText(null);
            } else {
                StringBuilder summary = new StringBuilder()
                        .append(member.getMemberId())
                        .append(" - ")
                        .append(member.getFullName());
                if (member.getPhone() != null && !member.getPhone().isBlank()) {
                    summary.append(" | ").append(member.getPhone().trim());
                }
                if (member.getEmail() != null && !member.getEmail().isBlank()) {
                    summary.append(" | ").append(member.getEmail().trim());
                }
                setText(summary.toString());
            }
        }
    }
}