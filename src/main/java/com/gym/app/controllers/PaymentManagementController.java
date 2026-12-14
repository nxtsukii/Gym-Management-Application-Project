package com.gym.app.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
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
    private static final Logger LOGGER =
            Logger.getLogger(PaymentManagementController.class.getName());
    private static final String PAYMENT_DETAILS_DIALOG_FXML =
            "/views/frontdesk/PaymentDetailsDialog.fxml";
    private static final String APP_CSS = "/css/app.css";
    private static final NumberFormat VND_FORMATTER =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

    private final ListChangeListener<Member> membersListener =
            change -> paymentTable.refresh();
    private final ListChangeListener<PaymentRecord> paymentRecordsListener =
            change -> paymentTable.refresh();

    @FXML
    public void initialize() {
        setupPaymentTable();
    }

    public void setSharedData(
            ObservableList<Member> sharedMembers,
            ObservableList<Membership> sharedMemberships,
            ObservableList<PaymentRecord> sharedPaymentRecords) {
        detachSharedDataListeners();
        members = Objects.requireNonNull(
                sharedMembers, "Shared member data must not be null.");
        memberships = Objects.requireNonNull(
                sharedMemberships, "Shared membership data must not be null.");
        paymentRecords = Objects.requireNonNull(
                sharedPaymentRecords, "Shared payment data must not be null.");

        SortedList<PaymentRecord> sortedPayments = new SortedList<>(paymentRecords);
        sortedPayments.comparatorProperty().bind(paymentTable.comparatorProperty());
        paymentTable.setItems(sortedPayments);
        members.addListener(membersListener);
        paymentRecords.addListener(paymentRecordsListener);
        paymentTable.refresh();
    }

    private void setupPaymentTable() {
        paymentIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().paymentId()));
        paymentMembershipIdColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().membershipId()));
        paymentAmountColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().amount()));
        paymentPaidAtColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        DATE_TIME_FORMATTER.format(cellData.getValue().paidAt())));
        paymentAmountColumn.setCellFactory(column -> createAmountCell());
        paymentActionsColumn.setSortable(false);
        paymentActionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button receiptButton = new Button("View Receipt");

            {
                receiptButton.getStyleClass().setAll("secondary-button");
                receiptButton.setOnAction(event -> {
                    PaymentRecord payment =
                            getTableRow() == null ? null : getTableRow().getItem();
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
        paymentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }

    private TableCell<PaymentRecord, BigDecimal> createAmountCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : formatVnd(amount));
                setAlignment(Pos.CENTER_RIGHT);
            }
        };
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
            Window owner = paymentTable.getScene() == null
                    ? null
                    : paymentTable.getScene().getWindow();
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

    private void showNotice(
            Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type);
        Window owner = paymentTable.getScene() == null
                ? null
                : paymentTable.getScene().getWindow();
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
        if (paymentRecords != null) {
            paymentRecords.removeListener(paymentRecordsListener);
        }
    }

    private static String formatVnd(BigDecimal amount) {
        return VND_FORMATTER.format(amount) + " VND";
    }
}
