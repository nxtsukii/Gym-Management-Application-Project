package com.gym.app.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.models.PaymentRecord;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class PaymentManagementController {

    private static final Logger LOGGER = Logger.getLogger(PaymentManagementController.class.getName());
    private static final String RECORD_PAYMENT_DIALOG_FXML = "/views/frontdesk/RecordPaymentDialog.fxml";
    private static final String PAYMENT_DETAILS_DIALOG_FXML = "/views/frontdesk/PaymentDetailsDialog.fxml";
    private static final String APP_CSS = "/css/app.css";
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @FXML
    private TableView<Membership> unpaidMembershipTable;

    @FXML
    private TableColumn<Membership, Integer> unpaidMembershipIdColumn;

    @FXML
    private TableColumn<Membership, String> unpaidMemberNameColumn;

    @FXML
    private TableColumn<Membership, BigDecimal> unpaidFeeColumn;

    @FXML
    private TableColumn<Membership, Void> recordPaymentColumn;

    @FXML
    private TableView<PaymentRecord> paymentTable;

    @FXML
    private TableColumn<PaymentRecord, Integer> paymentIdColumn;

    @FXML
    private TableColumn<PaymentRecord, Integer> paymentMembershipIdColumn;

    @FXML
    private TableColumn<PaymentRecord, BigDecimal> paymentAmountColumn;

    @FXML
    private TableColumn<PaymentRecord, String> paymentPaidAtColumn;

    @FXML
    private TableColumn<PaymentRecord, Void> paymentActionsColumn;

    private ObservableList<Member> members;
    private ObservableList<Membership> memberships;
    private ObservableList<PaymentRecord> paymentRecords;
    private FilteredList<Membership> unpaidMemberships;

    private final ListChangeListener<Member> membersListener =
            change -> refreshMemberNames();
    private final ListChangeListener<Membership> membershipsListener =
            change -> refreshMembershipData();
    private final ListChangeListener<PaymentRecord> paymentRecordsListener =
            change -> refreshPaymentData();

    @FXML
    public void initialize() {
        setupUnpaidMembershipTable();
        setupPaymentTable();
    }

    public void setSharedData(ObservableList<Member> sharedMembers,
                              ObservableList<Membership> sharedMemberships,
                              ObservableList<PaymentRecord> sharedPaymentRecords) {
        detachSharedDataListeners();
        members = Objects.requireNonNull(sharedMembers, "Shared member data must not be null.");
        memberships = Objects.requireNonNull(sharedMemberships, "Shared membership data must not be null.");
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment data must not be null.");

        unpaidMemberships = new FilteredList<>(memberships, this::isUnpaid);
        SortedList<Membership> sortedMemberships = new SortedList<>(unpaidMemberships);
        sortedMemberships.comparatorProperty().bind(unpaidMembershipTable.comparatorProperty());
        unpaidMembershipTable.setItems(sortedMemberships);

        SortedList<PaymentRecord> sortedPayments = new SortedList<>(paymentRecords);
        sortedPayments.comparatorProperty().bind(paymentTable.comparatorProperty());
        paymentTable.setItems(sortedPayments);

        members.addListener(membersListener);
        memberships.addListener(membershipsListener);
        paymentRecords.addListener(paymentRecordsListener);
        refreshMembershipData();
        refreshPaymentData();
    }

    private void setupUnpaidMembershipTable() {
        unpaidMembershipIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getMembershipId()));
        unpaidMemberNameColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(memberName(cellData.getValue())));
        unpaidFeeColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getFee()));
        unpaidFeeColumn.setCellFactory(column -> createAmountCell());
        recordPaymentColumn.setSortable(false);
        recordPaymentColumn.setCellFactory(column -> new TableCell<>() {
            private final Button recordButton = new Button("Record Payment");

            {
                recordButton.getStyleClass().setAll("action-primary-button");
                recordButton.setOnAction(event -> {
                    Membership membership = getTableRow() == null ? null : getTableRow().getItem();
                    if (membership != null) {
                        openRecordPaymentDialog(membership);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null
                        ? null
                        : recordButton);
            }
        });
        unpaidMembershipTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private void setupPaymentTable() {
        paymentIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().paymentId()));
        paymentMembershipIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().membershipId()));
        paymentAmountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().amount()));
        paymentPaidAtColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(DATE_TIME_FORMATTER.format(cellData.getValue().paidAt())));
        paymentAmountColumn.setCellFactory(column -> createAmountCell());
        paymentActionsColumn.setSortable(false);
        paymentActionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button receiptButton = new Button("View Receipt");

            {
                receiptButton.getStyleClass().setAll("secondary-button");
                receiptButton.setOnAction(event -> {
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
                        : receiptButton);
            }
        });
        paymentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private <S> TableCell<S, BigDecimal> createAmountCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : formatVnd(amount));
                setAlignment(Pos.CENTER_RIGHT);
            }
        };
    }

    private void refreshMemberNames() {
        unpaidMembershipTable.refresh();
        paymentTable.refresh();
    }

    private void refreshMembershipData() {
        if (unpaidMemberships != null) {
            unpaidMemberships.setPredicate(this::isUnpaid);
        }
        unpaidMembershipTable.refresh();
    }

    private void refreshPaymentData() {
        if (unpaidMemberships != null) {
            unpaidMemberships.setPredicate(this::isUnpaid);
        }
        unpaidMembershipTable.refresh();
        paymentTable.refresh();
    }

    private boolean isUnpaid(Membership membership) {
        return paymentRecords == null || paymentRecords.stream()
                .noneMatch(payment -> payment.membershipId() == membership.getMembershipId());
    }

    private String memberName(Membership membership) {
        return members.stream()
                .filter(member -> member.getMemberId() == membership.getMemberId())
                .map(Member::getFullName)
                .findFirst()
                .orElse("Member " + membership.getMemberId() + " (not found)");
    }

    private void openRecordPaymentDialog(Membership selectedMembership) {
        Membership membership = findMembership(selectedMembership.getMembershipId());
        if (membership == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Membership Unavailable",
                    "This membership could not be found",
                    "Refresh the payment screen and select an existing membership.");
            return;
        }
        if (paymentRecords == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Payment Data Unavailable",
                    "Unable to record payment",
                    "Shared payment records are unavailable.");
            return;
        }
        if (hasPayment(membership.getMembershipId())) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Membership Already Paid",
                    "A payment already exists",
                    "Membership " + membership.getMembershipId() + " already has a payment record.");
            refreshMembershipData();
            return;
        }

        Member member = findMember(membership.getMemberId());
        if (member == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Member Unavailable",
                    "Unable to resolve the membership owner",
                    "No member with ID " + membership.getMemberId() + " exists in the shared member list.");
            return;
        }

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
            dialogController.setupForPayment(membership, member.getFullName());

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(unpaidMembershipTable.getScene().getWindow());
            dialogStage.setTitle("Record Membership Payment");
            dialogStage.setResizable(false);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();

            if (dialogController.isConfirmed()) {
                recordPayment(membership.getMembershipId(), dialogController.getConfirmedAmount());
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open RecordPaymentDialog.fxml.", e);
            showNotice(
                    Alert.AlertType.ERROR,
                    "Unable to Record Payment",
                    "The payment form could not be opened",
                    "An error occurred while loading the payment form: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException e) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Unable to Record Payment",
                    "The payment form could not be prepared",
                    e.getMessage());
        }
    }

    private void recordPayment(int membershipId, BigDecimal amount) {
        Membership membership = findMembership(membershipId);
        if (membership == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Membership Unavailable",
                    "Unable to record payment",
                    "The selected membership no longer exists.");
            return;
        }
        if (hasPayment(membershipId)) {
            showNotice(
                    Alert.AlertType.WARNING,
                    "Membership Already Paid",
                    "A payment already exists",
                    "Membership " + membershipId + " already has a payment record.");
            refreshMembershipData();
            return;
        }

        try {
            validatePaymentAmount(amount, membership.getFee());
            PaymentRecord payment = new PaymentRecord(
                    generateNextPaymentId(),
                    membershipId,
                    amount,
                    LocalDateTime.now().withNano(0));
            paymentRecords.add(payment);
            showPaymentDetails(payment);
        } catch (IllegalArgumentException | NullPointerException e) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Invalid Payment",
                    "The payment was not recorded",
                    e.getMessage());
        }
    }

    static void validatePaymentAmount(BigDecimal amount, BigDecimal membershipFee) {
        Objects.requireNonNull(amount, "Payment amount must not be null.");
        Objects.requireNonNull(membershipFee, "Membership fee must not be null.");
        validateSchemaAmount(amount, "Payment amount");
        validateSchemaAmount(membershipFee, "Membership fee");
        if (amount.compareTo(membershipFee) != 0) {
            throw new IllegalArgumentException("Payment amount must equal the membership fee.");
        }
    }

    static boolean hasPaymentForMembership(List<PaymentRecord> payments, int membershipId) {
        Objects.requireNonNull(payments, "Payment records must not be null.");
        return payments.stream().anyMatch(payment -> payment.membershipId() == membershipId);
    }

    private static void validateSchemaAmount(BigDecimal amount, String fieldName) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " must be non-negative.");
        }
        BigDecimal normalizedAmount = amount.stripTrailingZeros();
        if (normalizedAmount.scale() > 0) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
        if (normalizedAmount.precision() - normalizedAmount.scale() > 12) {
            throw new IllegalArgumentException(fieldName + " must not exceed DECIMAL(12,0).");
        }
    }

    private boolean hasPayment(int membershipId) {
        return hasPaymentForMembership(paymentRecords, membershipId);
    }

    private int generateNextPaymentId() {
        return paymentRecords.stream()
                .mapToInt(PaymentRecord::paymentId)
                .max()
                .orElse(0) + 1;
    }

    private Membership findMembership(int membershipId) {
        return memberships.stream()
                .filter(candidate -> candidate.getMembershipId() == membershipId)
                .findFirst()
                .orElse(null);
    }

    private Member findMember(int memberId) {
        return members.stream()
                .filter(candidate -> candidate.getMemberId() == memberId)
                .findFirst()
                .orElse(null);
    }

    private void showPaymentDetails(PaymentRecord payment) {
        Membership membership = findMembership(payment.membershipId());
        if (membership == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Receipt Unavailable",
                    "The linked membership could not be found",
                    "Payment " + payment.paymentId() + " references missing membership "
                            + payment.membershipId() + ".");
            return;
        }
        Member member = findMember(membership.getMemberId());
        if (member == null) {
            showNotice(
                    Alert.AlertType.ERROR,
                    "Receipt Unavailable",
                    "The member could not be found",
                    "Membership " + membership.getMembershipId() + " references missing member "
                            + membership.getMemberId() + ".");
            return;
        }

        URL dialogResource = getClass().getResource(PAYMENT_DETAILS_DIALOG_FXML);
        if (dialogResource == null) {
            LOGGER.severe("PaymentDetailsDialog.fxml was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Receipt Unavailable",
                    "Unable to view payment receipt",
                    "The Payment Details dialog could not be loaded.");
            return;
        }
        URL stylesheet = getClass().getResource(APP_CSS);
        if (stylesheet == null) {
            LOGGER.severe("app.css was not found.");
            showNotice(
                    Alert.AlertType.ERROR,
                    "Stylesheet Unavailable",
                    "Unable to view payment receipt",
                    "The shared application stylesheet could not be loaded.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(dialogResource);
            Parent root = loader.load();
            PaymentDetailsDialogController dialogController = loader.getController();
            dialogController.setPayment(payment, member.getFullName());

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            Window owner = paymentTable.getScene() == null ? null : paymentTable.getScene().getWindow();
            if (owner != null) {
                dialogStage.initOwner(owner);
            }
            dialogStage.setTitle("Payment Receipt");
            dialogStage.setResizable(false);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open PaymentDetailsDialog.fxml.", e);
            showNotice(
                    Alert.AlertType.ERROR,
                    "Receipt Unavailable",
                    "The payment receipt could not be displayed",
                    "An error occurred while loading the receipt: " + e.getMessage());
        }
    }

    private void showNotice(Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type);
        Window owner = paymentTable.getScene() == null ? null : paymentTable.getScene().getWindow();
        if (owner == null && unpaidMembershipTable.getScene() != null) {
            owner = unpaidMembershipTable.getScene().getWindow();
        }
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void detachSharedDataListeners() {
        if (members != null) {
            members.removeListener(membersListener);
        }
        if (memberships != null) {
            memberships.removeListener(membershipsListener);
        }
        if (paymentRecords != null) {
            paymentRecords.removeListener(paymentRecordsListener);
        }
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
