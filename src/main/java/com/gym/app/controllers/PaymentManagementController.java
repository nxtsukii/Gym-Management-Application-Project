package com.gym.app.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.models.Fee;
import com.gym.app.models.PaymentRecord;
import com.gym.app.utils.SessionContext;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class PaymentManagementController {

    private static final Logger LOGGER = Logger.getLogger(PaymentManagementController.class.getName());
    private static final String ALL_CATEGORIES = "All Categories";
    private static final String ALL_OUTSTANDING_FEES = "All Outstanding";
    private static final String ALL_PAYMENT_STATUSES = "All Payment Statuses";
    private static final String RECORD_PAYMENT_DIALOG_FXML = "/views/frontdesk/RecordPaymentDialog.fxml";
    private static final String PAYMENT_DETAILS_DIALOG_FXML = "/views/frontdesk/PaymentDetailsDialog.fxml";
    private static final String VOID_PAYMENT_DIALOG_FXML = "/views/frontdesk/VoidPaymentDialog.fxml";
    private static final String APP_CSS = "/css/app.css";
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @FXML
    private Label totalRevenueLabel;

    @FXML
    private Label outstandingFeesLabel;

    @FXML
    private Label overdueFeesLabel;

    @FXML
    private Label totalTransactionsLabel;

    @FXML
    private TextField feeSearchField;

    @FXML
    private ComboBox<String> feeCategoryFilter;

    @FXML
    private ComboBox<String> feeStatusFilter;

    @FXML
    private Button recordFullPaymentButton;

    @FXML
    private Label feeCountLabel;

    @FXML
    private TableView<Fee> feeTable;

    @FXML
    private TableColumn<Fee, String> feeIdColumn;

    @FXML
    private TableColumn<Fee, String> feeMemberColumn;

    @FXML
    private TableColumn<Fee, String> feeCategoryColumn;

    @FXML
    private TableColumn<Fee, String> feeDescriptionColumn;

    @FXML
    private TableColumn<Fee, BigDecimal> feeAmountColumn;

    @FXML
    private TableColumn<Fee, String> feeDueDateColumn;

    @FXML
    private TableColumn<Fee, Fee.Status> feeStatusColumn;

    @FXML
    private Label feeDetailsEmptyLabel;

    @FXML
    private VBox feeDetailsBox;

    @FXML
    private Label detailFeeIdLabel;

    @FXML
    private Label detailMemberIdLabel;

    @FXML
    private Label detailMemberNameLabel;

    @FXML
    private Label detailCategoryLabel;

    @FXML
    private Label detailDescriptionLabel;

    @FXML
    private Label detailAmountLabel;

    @FXML
    private Label detailDueDateLabel;

    @FXML
    private Label detailStatusLabel;

    @FXML
    private TextField paymentSearchField;

    @FXML
    private ComboBox<String> paymentStatusFilter;

    @FXML
    private Label paymentCountLabel;

    @FXML
    private TableView<PaymentRecord> paymentTable;

    @FXML
    private TableColumn<PaymentRecord, String> paymentIdColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentFeeIdColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentMemberColumn;

    @FXML
    private TableColumn<PaymentRecord, BigDecimal> paymentAmountColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentMethodColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentDateColumn;

    @FXML
    private TableColumn<PaymentRecord, String> recordedByColumn;

    @FXML
    private TableColumn<PaymentRecord, PaymentRecord.Status> paymentStatusColumn;

    @FXML
    private TableColumn<PaymentRecord, Void> paymentActionsColumn;

    @FXML
    private PaymentReportController paymentReportController;

    private ObservableList<Fee> fees;
    private ObservableList<PaymentRecord> paymentRecords;
    private FilteredList<Fee> filteredFees;
    private FilteredList<PaymentRecord> filteredPayments;
    private final Map<Fee, ChangeListener<Fee.Status>> feeStatusListeners = new IdentityHashMap<>();
    private final ListChangeListener<Fee> feeListListener = change -> {
        while (change.next()) {
            change.getRemoved().forEach(this::removeFeeStatusListener);
            change.getAddedSubList().forEach(this::addFeeStatusListener);
        }
        refreshFeeData();
    };
    private final ListChangeListener<PaymentRecord> paymentListListener =
            change -> refreshPaymentData();

    @FXML
    public void initialize() {
        setupFilters();
        setupFeeTable();
        setupPaymentTable();

        feeTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldSelection, newSelection) -> updateFeeDetails(newSelection));
        feeSearchField.textProperty().addListener((observable, oldValue, newValue) -> applyFeeFilters());
        feeCategoryFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFeeFilters());
        feeStatusFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFeeFilters());
        paymentSearchField.textProperty().addListener((observable, oldValue, newValue) -> applyPaymentFilters());
        paymentStatusFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyPaymentFilters());
    }

    public void setSharedData(ObservableList<Fee> sharedFees,
                              ObservableList<PaymentRecord> sharedPaymentRecords) {
        detachSharedDataListeners();
        fees = Objects.requireNonNull(sharedFees, "Shared fee data must not be null.");
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment data must not be null.");

        fees.forEach(this::addFeeStatusListener);
        bindTableData();
        Objects.requireNonNull(paymentReportController, "Payment report view must be loaded.")
                .setSharedPayments(paymentRecords);
        fees.addListener(feeListListener);
        paymentRecords.addListener(paymentListListener);
        refreshFeeData();
        refreshPaymentData();
        Platform.runLater(this::scrollPaymentTableToLeft);
    }

    private void setupFilters() {
        feeCategoryFilter.getItems().setAll(ALL_CATEGORIES);
        for (Fee.Category category : Fee.Category.values()) {
            feeCategoryFilter.getItems().add(category.getDisplayName());
        }
        feeCategoryFilter.setValue(ALL_CATEGORIES);

        feeStatusFilter.getItems().setAll(
                ALL_OUTSTANDING_FEES,
                Fee.Status.UNPAID.getDisplayName(),
                Fee.Status.OVERDUE.getDisplayName());
        feeStatusFilter.setValue(ALL_OUTSTANDING_FEES);

        paymentStatusFilter.getItems().setAll(
                ALL_PAYMENT_STATUSES,
                PaymentRecord.Status.COMPLETED.getDisplayName(),
                PaymentRecord.Status.VOIDED.getDisplayName());
        paymentStatusFilter.setValue(ALL_PAYMENT_STATUSES);
    }

    private void setupFeeTable() {
        feeIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().getFeeId()));
        feeMemberColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(memberDisplay(cellData.getValue().getMemberName())));
        feeCategoryColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().getCategory().getDisplayName()));
        feeDescriptionColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().getDescription()));
        feeAmountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getAmount()));
        feeDueDateColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(DATE_FORMATTER.format(cellData.getValue().getDueDate())));
        feeStatusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        feeAmountColumn.setCellFactory(column -> createAmountCell());
        feeStatusColumn.setCellFactory(column -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(Fee.Status status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                badge.setText(status.getDisplayName());
                badge.getStyleClass().setAll(feeStatusStyle(status));
                setGraphic(badge);
                setText(null);
            }
        });
        feeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private void setupPaymentTable() {
        paymentIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().paymentId()));
        paymentFeeIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().feeId()));
        paymentMemberColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(memberDisplay(cellData.getValue().memberName())));
        paymentAmountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().amount()));
        paymentMethodColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().paymentMethod().getDisplayName()));
        paymentDateColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(DATE_FORMATTER.format(cellData.getValue().paymentDate())));
        recordedByColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().recordingStaffName()));
        paymentStatusColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().status()));
        paymentAmountColumn.setCellFactory(column -> createAmountCell());
        paymentStatusColumn.setCellFactory(column -> new TableCell<>() {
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
        paymentActionsColumn.setSortable(false);
        paymentActionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button detailsButton = new Button("View Details");

            {
                detailsButton.getStyleClass().setAll("secondary-button");
                detailsButton.setOnAction(event -> {
                    PaymentRecord payment = getTableRow() == null ? null : getTableRow().getItem();
                    if (payment != null) {
                        showPaymentDetails(payment);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null
                        ? null
                        : detailsButton);
            }
        });
        paymentTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    private <S> TableCell<S, BigDecimal> createAmountCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : VND_FORMATTER.format(amount) + " VND");
                setAlignment(Pos.CENTER_RIGHT);
            }
        };
    }

    private void bindTableData() {
        filteredFees = new FilteredList<>(fees, fee -> true);
        SortedList<Fee> sortedFees = new SortedList<>(filteredFees);
        sortedFees.comparatorProperty().bind(feeTable.comparatorProperty());
        feeTable.setItems(sortedFees);

        filteredPayments = new FilteredList<>(paymentRecords, payment -> true);
        SortedList<PaymentRecord> sortedPayments = new SortedList<>(filteredPayments);
        sortedPayments.comparatorProperty().bind(paymentTable.comparatorProperty());
        paymentTable.setItems(sortedPayments);
    }

    private void scrollPaymentTableToLeft() {
        paymentTable.applyCss();
        paymentTable.layout();
        paymentTable.lookupAll(".scroll-bar").stream()
                .filter(ScrollBar.class::isInstance)
                .map(ScrollBar.class::cast)
                .filter(scrollBar -> scrollBar.getOrientation() == Orientation.HORIZONTAL)
                .findFirst()
                .ifPresent(scrollBar -> scrollBar.setValue(scrollBar.getMin()));
    }

    private void addFeeStatusListener(Fee fee) {
        ChangeListener<Fee.Status> listener =
                (observable, oldStatus, newStatus) -> handleFeeStatusChanged(fee);
        feeStatusListeners.put(fee, listener);
        fee.statusProperty().addListener(listener);
    }

    private void removeFeeStatusListener(Fee fee) {
        ChangeListener<Fee.Status> listener = feeStatusListeners.remove(fee);
        if (listener != null) {
            fee.statusProperty().removeListener(listener);
        }
    }

    private void handleFeeStatusChanged(Fee fee) {
        refreshFeeData();
    }

    private void refreshFeeData() {
        applyFeeFilters();
        feeTable.refresh();
        updateFeeCount();
        updateSummaryCards();
    }

    private void refreshPaymentData() {
        applyPaymentFilters();
        updatePaymentCount();
        updateSummaryCards();
    }

    private void applyFeeFilters() {
        if (filteredFees == null) {
            return;
        }
        String query = normalize(feeSearchField.getText());
        String selectedCategory = feeCategoryFilter.getValue();
        String selectedStatus = feeStatusFilter.getValue();

        filteredFees.setPredicate(fee -> {
            boolean outstanding = isOutstanding(fee);
            boolean matchesSearch = query.isEmpty()
                    || containsIgnoreCase(fee.getFeeId(), query)
                    || containsIgnoreCase(fee.getMemberId(), query)
                    || containsIgnoreCase(fee.getMemberName(), query)
                    || containsIgnoreCase(fee.getDescription(), query);
            boolean matchesCategory = ALL_CATEGORIES.equals(selectedCategory)
                    || fee.getCategory().getDisplayName().equals(selectedCategory);
            boolean matchesStatus = ALL_OUTSTANDING_FEES.equals(selectedStatus)
                    || fee.getStatus().getDisplayName().equals(selectedStatus);
            return outstanding && matchesSearch && matchesCategory && matchesStatus;
        });
        Fee selectedFee = feeTable.getSelectionModel().getSelectedItem();
        if (selectedFee != null && !filteredFees.contains(selectedFee)) {
            feeTable.getSelectionModel().clearSelection();
        }
        updateFeeCount();
    }

    private void applyPaymentFilters() {
        if (filteredPayments == null) {
            return;
        }
        String query = normalize(paymentSearchField.getText());
        String selectedStatus = paymentStatusFilter.getValue();

        filteredPayments.setPredicate(payment -> {
            boolean matchesSearch = query.isEmpty()
                    || containsIgnoreCase(payment.paymentId(), query)
                    || containsIgnoreCase(payment.feeId(), query)
                    || containsIgnoreCase(payment.memberId(), query)
                    || containsIgnoreCase(payment.memberName(), query)
                    || containsIgnoreCase(payment.paymentMethod().getDisplayName(), query)
                    || containsIgnoreCase(payment.recordingStaffName(), query);
            boolean matchesStatus = ALL_PAYMENT_STATUSES.equals(selectedStatus)
                    || payment.status().getDisplayName().equals(selectedStatus);
            return matchesSearch && matchesStatus;
        });
        updatePaymentCount();
    }

    private void updateSummaryCards() {
        if (fees == null || paymentRecords == null) {
            return;
        }
        BigDecimal revenue = paymentRecords.stream()
                .filter(payment -> payment.status() == PaymentRecord.Status.COMPLETED)
                .map(PaymentRecord::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = fees.stream()
                .filter(fee -> fee.getStatus() == Fee.Status.UNPAID || fee.getStatus() == Fee.Status.OVERDUE)
                .map(Fee::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overdue = fees.stream()
                .filter(fee -> fee.getStatus() == Fee.Status.OVERDUE)
                .map(Fee::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        totalRevenueLabel.setText(formatVnd(revenue));
        outstandingFeesLabel.setText(formatVnd(outstanding));
        overdueFeesLabel.setText(formatVnd(overdue));
        totalTransactionsLabel.setText(Integer.toString(paymentRecords.size()));
    }

    private void updateFeeCount() {
        if (feeCountLabel != null) {
            int shown = filteredFees == null ? 0 : filteredFees.size();
            long total = fees == null ? 0 : fees.stream().filter(PaymentManagementController::isOutstanding).count();
            feeCountLabel.setText("Showing " + shown + " of " + total + " outstanding fees");
        }
    }

    private void updateFeeDetails(Fee fee) {
        boolean hasSelection = fee != null && isOutstanding(fee);
        feeDetailsEmptyLabel.setManaged(!hasSelection);
        feeDetailsEmptyLabel.setVisible(!hasSelection);
        feeDetailsBox.setManaged(hasSelection);
        feeDetailsBox.setVisible(hasSelection);
        if (!hasSelection) {
            return;
        }

        detailFeeIdLabel.setText(fee.getFeeId());
        detailMemberIdLabel.setText(memberDisplay(fee.getMemberId()));
        detailMemberNameLabel.setText(memberDisplay(fee.getMemberName()));
        detailCategoryLabel.setText(fee.getCategory().getDisplayName());
        detailDescriptionLabel.setText(fee.getDescription());
        detailAmountLabel.setText(formatVnd(fee.getAmount()));
        detailDueDateLabel.setText(DATE_FORMATTER.format(fee.getDueDate()));
        detailStatusLabel.setText(fee.getStatus().getDisplayName());
        detailStatusLabel.getStyleClass().setAll(feeStatusStyle(fee.getStatus()));
    }

    private static boolean isOutstanding(Fee fee) {
        return fee.getStatus() == Fee.Status.UNPAID || fee.getStatus() == Fee.Status.OVERDUE;
    }

    private void updatePaymentCount() {
        if (paymentCountLabel != null) {
            int shown = filteredPayments == null ? 0 : filteredPayments.size();
            int total = paymentRecords == null ? 0 : paymentRecords.size();
            paymentCountLabel.setText("Showing " + shown + " of " + total + " transactions");
        }
    }

    @FXML
    private void handleRecordFullPayment() {
        Fee selectedFee = feeTable.getSelectionModel().getSelectedItem();
        if (selectedFee == null) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Select an Outstanding Fee",
                    "No fee selected",
                    "Select an Unpaid or Overdue fee before choosing Record Payment.");
            return;
        }

        if (selectedFee.getStatus() == Fee.Status.PAID) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Fee Already Paid",
                    "This fee cannot be paid again",
                    "Fee " + selectedFee.getFeeId() + " already has Paid status and is no longer outstanding.");
            return;
        }
        if (selectedFee.getStatus() == Fee.Status.CANCELLED) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Fee Cancelled",
                    "This fee cannot be paid",
                    "Fee " + selectedFee.getFeeId() + " is Cancelled and is no longer outstanding.");
            return;
        }
        if (selectedFee.getStatus() != Fee.Status.UNPAID
                && selectedFee.getStatus() != Fee.Status.OVERDUE) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Fee Not Eligible",
                    "This fee cannot be paid",
                    "Only Unpaid or Overdue fees can be paid.");
            return;
        }
        if (paymentRecords == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Payment Data Unavailable",
                    "Unable to open payment form",
                    "Shared payment records are unavailable.");
            return;
        }
        if (hasCompletedPayment(selectedFee)) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Payment Already Exists",
                    "This fee cannot be paid again",
                    "Fee " + selectedFee.getFeeId() + " already has a Completed payment record.");
            return;
        }

        String staffId = SessionContext.getCurrentUserId();
        String staffName = SessionContext.getCurrentDisplayName();
        if (staffId == null || staffId.isBlank() || staffName == null || staffName.isBlank()) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Session Unavailable",
                    "Unable to identify the recording staff member",
                    "A valid authenticated user session is required to record a payment.");
            return;
        }
        openRecordPaymentDialog(selectedFee, staffId, staffName);
    }

    @FXML
    private void handleFeeReset() {
        feeSearchField.clear();
        feeCategoryFilter.setValue(ALL_CATEGORIES);
        feeStatusFilter.setValue(ALL_OUTSTANDING_FEES);
        applyFeeFilters();
    }

    @FXML
    private void handleFeeSearch() {
        applyFeeFilters();
    }

    @FXML
    private void handlePaymentReset() {
        paymentSearchField.clear();
        paymentStatusFilter.setValue(ALL_PAYMENT_STATUSES);
        applyPaymentFilters();
    }

    @FXML
    private void handlePaymentSearch() {
        applyPaymentFilters();
    }

    @FXML
    private void handleVoidPayment() {
        PaymentRecord selectedPayment = paymentTable.getSelectionModel().getSelectedItem();
        if (selectedPayment == null) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Select a Payment",
                    "No payment selected",
                    "Select a payment record from Payment History before choosing Void Payment.");
            return;
        }
        if (paymentRecords == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Payment Data Unavailable",
                    "Unable to open the void form",
                    "Shared payment records are unavailable.");
            return;
        }

        PaymentRecord currentPayment = paymentRecords.stream()
                .filter(payment -> payment.paymentId().equals(selectedPayment.paymentId()))
                .findFirst()
                .orElse(null);
        if (currentPayment == null) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Payment Unavailable",
                    "This payment is no longer available",
                    "Refresh Payment History and select an existing payment record.");
            return;
        }
        if (currentPayment.status() == PaymentRecord.Status.VOIDED) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Payment Already Voided",
                    "This payment cannot be voided again",
                    "Payment " + currentPayment.paymentId() + " already has Voided status.");
            return;
        }
        if (currentPayment.status() != PaymentRecord.Status.COMPLETED) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Payment Not Eligible",
                    "This payment cannot be voided",
                    "Only Completed payments can be voided.");
            return;
        }

        String staffId = SessionContext.getCurrentUserId();
        String staffName = SessionContext.getCurrentDisplayName();
        if (staffId == null || staffId.isBlank() || staffName == null || staffName.isBlank()) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Session Unavailable",
                    "Unable to identify the staff member",
                    "A valid authenticated user session is required to void a payment.");
            return;
        }
        openVoidPaymentDialog(currentPayment);
    }

    private void openRecordPaymentDialog(Fee fee, String staffId, String staffName) {
        URL dialogResource = getClass().getResource(RECORD_PAYMENT_DIALOG_FXML);
        if (dialogResource == null) {
            LOGGER.severe("RecordPaymentDialog.fxml was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Dialog Unavailable",
                    "Unable to record payment",
                    "The Record Payment dialog could not be loaded.");
            return;
        }
        URL stylesheet = getClass().getResource(APP_CSS);
        if (stylesheet == null) {
            LOGGER.severe("app.css was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Stylesheet Unavailable",
                    "Unable to record payment",
                    "The shared application stylesheet could not be loaded.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(dialogResource);
            Parent root = loader.load();
            RecordPaymentDialogController dialogController = loader.getController();
            dialogController.setupForPayment(fee, paymentRecords, staffId, staffName);

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(paymentTable.getScene().getWindow());
            dialogStage.setTitle("Record Full Payment");
            dialogStage.setResizable(false);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();

            if (dialogController.isSaved()) {
                PaymentRecord payment = dialogController.getResultPayment();
                feeTable.refresh();
                paymentTable.refresh();
                updateSummaryCards();
                showNotice(
                        Alert.AlertType.INFORMATION,
                        "Payment Recorded",
                        "Payment completed",
                        "Payment " + payment.paymentId() + " for fee " + fee.getFeeId()
                                + " was recorded for " + formatVnd(payment.amount()) + ".");
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open RecordPaymentDialog.fxml.", e);
            showNotice(
                    Alert.AlertType.ERROR,
                    "Unable to Record Payment",
                    "The payment form could not be opened",
                    "An error occurred while loading the payment form: " + e.getMessage());
        } catch (IllegalStateException e) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Fee No Longer Eligible",
                    "This fee cannot be paid",
                    e.getMessage());
        }
    }

    private void openVoidPaymentDialog(PaymentRecord payment) {
        URL dialogResource = getClass().getResource(VOID_PAYMENT_DIALOG_FXML);
        if (dialogResource == null) {
            LOGGER.severe("VoidPaymentDialog.fxml was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Dialog Unavailable",
                    "Unable to void payment",
                    "The Void Payment dialog could not be loaded.");
            return;
        }
        URL stylesheet = getClass().getResource(APP_CSS);
        if (stylesheet == null) {
            LOGGER.severe("app.css was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Stylesheet Unavailable",
                    "Unable to void payment",
                    "The shared application stylesheet could not be loaded.");
            return;
        }

        PaymentRecord voidedPayment = null;
        try {
            FXMLLoader loader = new FXMLLoader(dialogResource);
            Parent root = loader.load();
            VoidPaymentDialogController dialogController = loader.getController();
            dialogController.setupForVoid(payment, paymentRecords);

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            Window owner = paymentTable.getScene() == null ? null : paymentTable.getScene().getWindow();
            if (owner != null) {
                dialogStage.initOwner(owner);
            }
            dialogStage.setTitle("Void Payment");
            dialogStage.setResizable(true);
            dialogStage.setMinWidth(560.0);
            dialogStage.setMinHeight(560.0);
            dialogStage.setWidth(640.0);
            dialogStage.setHeight(700.0);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();

            if (dialogController.isVoided()) {
                voidedPayment = dialogController.getVoidedPayment();
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open VoidPaymentDialog.fxml.", e);
            showNotice(
                    Alert.AlertType.ERROR,
                    "Unable to Void Payment",
                    "The void form could not be opened",
                    "An error occurred while loading the void form: " + e.getMessage());
            return;
        } catch (IllegalStateException e) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Payment No Longer Eligible",
                    "This payment cannot be voided",
                    e.getMessage());
            return;
        }

        if (voidedPayment != null) {
            showNotice(
                    Alert.AlertType.INFORMATION,
                    "Payment Voided",
                    "Payment voided successfully",
                    "Payment " + voidedPayment.paymentId()
                            + " is now Voided. The associated Fee status is unchanged.");
        }
    }

    private boolean hasCompletedPayment(Fee fee) {
        return paymentRecords.stream()
                .anyMatch(payment -> payment.feeId().equals(fee.getFeeId())
                        && payment.status() == PaymentRecord.Status.COMPLETED);
    }

    private void showNotice(Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type);
        Window owner = paymentTable.getScene() == null ? null : paymentTable.getScene().getWindow();
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showPaymentDetails(PaymentRecord payment) {
        URL dialogResource = getClass().getResource(PAYMENT_DETAILS_DIALOG_FXML);
        if (dialogResource == null) {
            LOGGER.severe("PaymentDetailsDialog.fxml was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Dialog Unavailable",
                    "Unable to view payment details",
                    "The Payment Details dialog could not be loaded.");
            return;
        }

        URL stylesheet = getClass().getResource(APP_CSS);
        if (stylesheet == null) {
            LOGGER.severe("app.css was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Stylesheet Unavailable",
                    "Unable to view payment details",
                    "The shared application stylesheet could not be loaded.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(dialogResource);
            Parent root = loader.load();
            PaymentDetailsDialogController dialogController = loader.getController();
            dialogController.setPayment(payment);

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            Window owner = paymentTable.getScene() == null ? null : paymentTable.getScene().getWindow();
            if (owner != null) {
                dialogStage.initOwner(owner);
            }
            dialogStage.setTitle("Payment Details");
            dialogStage.setResizable(true);
            dialogStage.setMinWidth(700.0);
            dialogStage.setMinHeight(560.0);
            dialogStage.setWidth(800.0);
            dialogStage.setHeight(720.0);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open PaymentDetailsDialog.fxml.", e);
            showNotice(
                    Alert.AlertType.ERROR,
                    "Unable to View Payment Details",
                    "The payment details could not be displayed",
                    "An error occurred while loading the details: " + e.getMessage());
        }
    }

    private void detachSharedDataListeners() {
        if (fees != null) {
            fees.removeListener(feeListListener);
            feeStatusListeners.forEach((fee, listener) -> fee.statusProperty().removeListener(listener));
            feeStatusListeners.clear();
        }
        if (paymentRecords != null) {
            paymentRecords.removeListener(paymentListListener);
        }
    }

    private static String feeStatusStyle(Fee.Status status) {
        return switch (status) {
            case UNPAID -> "badge-neutral";
            case OVERDUE -> "badge-expired";
            case PAID -> "badge-active";
            case CANCELLED -> "badge-inactive";
        };
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }

    private static String memberDisplay(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}
