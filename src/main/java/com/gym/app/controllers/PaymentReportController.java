package com.gym.app.controllers;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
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
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    @FXML
    private Label totalRevenueLabel;

    @FXML
    private Label transactionCountLabel;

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
    private TextField searchField;

    @FXML
    private Label resultCountLabel;

    @FXML
    private TableView<PaymentRecord> paymentTable;

    @FXML
    private TableColumn<PaymentRecord, Integer> paymentIdColumn;

    @FXML
    private TableColumn<PaymentRecord, Integer> membershipIdColumn;

    @FXML
    private TableColumn<PaymentRecord, BigDecimal> amountColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paidAtColumn;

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
                new ReadOnlyObjectWrapper<>(cellData.getValue().paymentId()));
        membershipIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().membershipId()));
        amountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().amount()));
        paidAtColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(DATE_TIME_FORMATTER.format(cellData.getValue().paidAt())));

        amountColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : formatVnd(amount));
                setAlignment(Pos.CENTER_RIGHT);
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
                .map(PaymentRecord::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        totalRevenueLabel.setText(formatVnd(revenue));
        transactionCountLabel.setText(Long.toString(dateRangePayments.size()));
    }

    private void updateResultCount() {
        int shown = filteredPayments == null ? 0 : filteredPayments.size();
        long inRange = paymentRecords == null || !dateRangeValid
                ? 0
                : paymentRecords.stream().filter(this::isWithinDateRange).count();
        resultCountLabel.setText("Showing " + shown + " of " + inRange + " payments");
    }

    private boolean isWithinDateRange(PaymentRecord payment) {
        if (!dateRangeValid || rangeStart == null || rangeEnd == null) {
            return false;
        }
        LocalDate paidDate = payment.paidAt().toLocalDate();
        return !paidDate.isBefore(rangeStart) && !paidDate.isAfter(rangeEnd);
    }

    private static boolean matchesSearch(PaymentRecord payment, String query) {
        return query.isEmpty()
                || Integer.toString(payment.paymentId()).contains(query)
                || Integer.toString(payment.membershipId()).contains(query);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
