package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.gym.app.models.PaymentRecord;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

public class PaymentReportController {

    private static final String TODAY = "Today";
    private static final String THIS_WEEK = "This Week";
    private static final String THIS_MONTH = "This Month";
    private static final String CUSTOM_RANGE = "Custom Date Range";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    private Label totalRevenueLabel;

    @FXML
    private Label completedTransactionsLabel;

    @FXML
    private Label voidedTransactionsLabel;

    @FXML
    private ComboBox<String> dateRangeFilter;

    @FXML
    private HBox customDateRangeBox;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    @FXML
    private Label dateRangeValidationLabel;

    @FXML
    private Label cashRevenueLabel;

    @FXML
    private Label cardRevenueLabel;

    @FXML
    private Label bankTransferRevenueLabel;

    @FXML
    private Label otherRevenueLabel;

    @FXML
    private TextField searchField;

    @FXML
    private Label resultCountLabel;

    @FXML
    private TableView<PaymentRecord> paymentTable;

    @FXML
    private TableColumn<PaymentRecord, String> paymentIdColumn;

    @FXML
    private TableColumn<PaymentRecord, String> feeIdColumn;

    @FXML
    private TableColumn<PaymentRecord, String> memberColumn;

    @FXML
    private TableColumn<PaymentRecord, BigDecimal> amountColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentMethodColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentDateColumn;

    @FXML
    private TableColumn<PaymentRecord, String> recordedByColumn;

    @FXML
    private TableColumn<PaymentRecord, PaymentRecord.Status> statusColumn;

    private final Map<PaymentRecord.PaymentMethod, Label> methodRevenueLabels =
            new EnumMap<>(PaymentRecord.PaymentMethod.class);
    private final ListChangeListener<PaymentRecord> paymentListListener = change -> refreshReport();
    private ObservableList<PaymentRecord> paymentRecords;
    private FilteredList<PaymentRecord> filteredPayments;
    private LocalDate rangeStart;
    private LocalDate rangeEnd;
    private boolean dateRangeValid = true;

    @FXML
    public void initialize() {
        LocalDate today = LocalDate.now();
        rangeStart = today.withDayOfMonth(1);
        rangeEnd = today;
        startDatePicker.setValue(rangeStart);
        endDatePicker.setValue(today);

        dateRangeFilter.getItems().setAll(TODAY, THIS_WEEK, THIS_MONTH, CUSTOM_RANGE);
        dateRangeFilter.setValue(THIS_MONTH);
        customDateRangeBox.setManaged(false);
        customDateRangeBox.setVisible(false);

        methodRevenueLabels.put(PaymentRecord.PaymentMethod.CASH, cashRevenueLabel);
        methodRevenueLabels.put(PaymentRecord.PaymentMethod.CARD, cardRevenueLabel);
        methodRevenueLabels.put(PaymentRecord.PaymentMethod.BANK_TRANSFER, bankTransferRevenueLabel);
        methodRevenueLabels.put(PaymentRecord.PaymentMethod.OTHER, otherRevenueLabel);

        setupPaymentTable();
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        dateRangeFilter.valueProperty().addListener(
                (observable, oldValue, newValue) -> handleDateRangeSelection(newValue));
    }

    public void setSharedPayments(ObservableList<PaymentRecord> sharedPaymentRecords) {
        if (paymentRecords != null) {
            paymentRecords.removeListener(paymentListListener);
        }
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment data must not be null.");

        filteredPayments = new FilteredList<>(paymentRecords, payment -> true);
        SortedList<PaymentRecord> sortedPayments = new SortedList<>(filteredPayments);
        sortedPayments.comparatorProperty().bind(paymentTable.comparatorProperty());
        paymentTable.setItems(sortedPayments);
        paymentRecords.addListener(paymentListListener);
        refreshReport();
    }

    private void setupPaymentTable() {
        paymentIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().paymentId()));
        feeIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().feeId()));
        memberColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(displayValue(cellData.getValue().memberName())));
        amountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().amount()));
        paymentMethodColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().paymentMethod().getDisplayName()));
        paymentDateColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(DATE_FORMATTER.format(cellData.getValue().paymentDate())));
        recordedByColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().recordingStaffName()));
        statusColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().status()));

        amountColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : formatVnd(amount));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(PaymentRecord.Status status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                badge.setText(status.getDisplayName());
                badge.getStyleClass().setAll(
                        status == PaymentRecord.Status.COMPLETED ? "badge-active" : "badge-inactive");
                setGraphic(badge);
                setText(null);
            }
        });
        paymentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private void handleDateRangeSelection(String selectedRange) {
        boolean customRange = CUSTOM_RANGE.equals(selectedRange);
        customDateRangeBox.setManaged(customRange);
        customDateRangeBox.setVisible(customRange);
        dateRangeValidationLabel.setText("");

        if (customRange) {
            applyCustomDateRange();
            return;
        }

        LocalDate today = LocalDate.now();
        if (TODAY.equals(selectedRange)) {
            rangeStart = today;
            rangeEnd = today;
        } else if (THIS_WEEK.equals(selectedRange)) {
            rangeStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            rangeEnd = rangeStart.plusDays(6);
        } else {
            rangeStart = today.withDayOfMonth(1);
            rangeEnd = today;
        }
        dateRangeValid = true;
        refreshReport();
    }

    @FXML
    private void handleApplyCustomRange() {
        applyCustomDateRange();
    }

    private void applyCustomDateRange() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start == null || end == null) {
            dateRangeValid = false;
            dateRangeValidationLabel.setText("Select both a start and end date.");
            refreshReport();
            return;
        }
        if (end.isBefore(start)) {
            dateRangeValid = false;
            dateRangeValidationLabel.setText("The end date must be on or after the start date.");
            refreshReport();
            return;
        }

        rangeStart = start;
        rangeEnd = end;
        dateRangeValid = true;
        dateRangeValidationLabel.setText("");
        refreshReport();
    }

    @FXML
    private void handleSearch() {
        if (CUSTOM_RANGE.equals(dateRangeFilter.getValue())) {
            applyCustomDateRange();
        } else {
            applyFilters();
        }
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        boolean alreadyShowingThisMonth = THIS_MONTH.equals(dateRangeFilter.getValue());
        dateRangeFilter.setValue(THIS_MONTH);
        if (alreadyShowingThisMonth) {
            handleDateRangeSelection(THIS_MONTH);
        }
    }

    private void refreshReport() {
        if (paymentRecords == null) {
            return;
        }
        applyFilters();
        updateSummaryCards();
    }

    private void applyFilters() {
        if (filteredPayments == null) {
            return;
        }
        String query = normalize(searchField.getText());
        filteredPayments.setPredicate(payment ->
                isWithinDateRange(payment) && matchesSearch(payment, query));
        updateResultCount();
    }

    private void updateSummaryCards() {
        var dateRangePayments = paymentRecords.stream()
                .filter(this::isWithinDateRange)
                .toList();
        BigDecimal revenue = dateRangePayments.stream()
                .filter(payment -> payment.status() == PaymentRecord.Status.COMPLETED)
                .map(PaymentRecord::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long completedCount = dateRangePayments.stream()
                .filter(payment -> payment.status() == PaymentRecord.Status.COMPLETED)
                .count();
        long voidedCount = dateRangePayments.stream()
                .filter(payment -> payment.status() == PaymentRecord.Status.VOIDED)
                .count();

        totalRevenueLabel.setText(formatVnd(revenue));
        completedTransactionsLabel.setText(Long.toString(completedCount));
        voidedTransactionsLabel.setText(Long.toString(voidedCount));

        for (PaymentRecord.PaymentMethod method : PaymentRecord.PaymentMethod.values()) {
            BigDecimal methodRevenue = dateRangePayments.stream()
                    .filter(payment -> payment.status() == PaymentRecord.Status.COMPLETED)
                    .filter(payment -> payment.paymentMethod() == method)
                    .map(PaymentRecord::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            methodRevenueLabels.get(method).setText(formatVnd(methodRevenue));
        }
    }

    private void updateResultCount() {
        int shown = filteredPayments == null ? 0 : filteredPayments.size();
        long inRange = paymentRecords == null || !dateRangeValid
                ? 0
                : paymentRecords.stream().filter(this::isWithinDateRange).count();
        resultCountLabel.setText("Showing " + shown + " of " + inRange + " transactions");
    }

    private boolean isWithinDateRange(PaymentRecord payment) {
        if (!dateRangeValid || rangeStart == null || rangeEnd == null) {
            return false;
        }
        LocalDate paymentDate = payment.paymentDate();
        return !paymentDate.isBefore(rangeStart) && !paymentDate.isAfter(rangeEnd);
    }

    private static boolean matchesSearch(PaymentRecord payment, String query) {
        return query.isEmpty()
                || containsIgnoreCase(payment.paymentId(), query)
                || containsIgnoreCase(payment.feeId(), query)
                || containsIgnoreCase(payment.memberName(), query);
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String displayValue(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
