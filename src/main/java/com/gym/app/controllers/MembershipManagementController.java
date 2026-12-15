package com.gym.app.controllers;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.models.PaymentRecord;
import com.gym.app.services.MembershipService;
import com.gym.app.services.PaymentService;
import com.gym.app.utils.AlertUtil;
import com.gym.app.utils.SearchText;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

public class MembershipManagementController {

    private static final Logger LOGGER = Logger.getLogger(MembershipManagementController.class.getName());
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String ALL_STATUSES = "All";

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> statusFilterComboBox;
    @FXML
    private Label feedbackBanner;
    @FXML
    private Label membershipCountLabel;
    @FXML
    private TableView<Membership> membershipTable;
    @FXML
    private TableColumn<Membership, Integer> membershipIdColumn;
    @FXML
    private TableColumn<Membership, String> memberColumn;
    @FXML
    private TableColumn<Membership, LocalDate> startDateColumn;
    @FXML
    private TableColumn<Membership, LocalDate> endDateColumn;
    @FXML
    private TableColumn<Membership, BigDecimal> feeColumn;
    @FXML
    private TableColumn<Membership, Boolean> enabledColumn;
    @FXML private TableColumn<Membership, String> statusColumn;
    @FXML private TableColumn<Membership, Void> actionsColumn;

    private ObservableList<Member> members;
    private ObservableList<Membership> memberships;
    private ObservableList<PaymentRecord> paymentRecords;
    private MembershipService membershipService;
    private PaymentService paymentService;
    private FilteredList<Membership> filteredMemberships;
    private Integer focusedMembershipId;

    @FXML
    public void initialize() {
        statusFilterComboBox.getItems().setAll(ALL_STATUSES, "Active", "Expired", "Inactive");
        statusFilterComboBox.setValue(ALL_STATUSES);
        setupTableColumns();
        setupMembershipRowClick();
        membershipTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    public void setSharedData(ObservableList<Member> sharedMembers,
                              ObservableList<Membership> sharedMemberships,
                              ObservableList<PaymentRecord> sharedPaymentRecords,
                              MembershipService sharedMembershipService,
                              PaymentService sharedPaymentService) {
        members = Objects.requireNonNull(sharedMembers, "Shared members must not be null.");
        memberships = Objects.requireNonNull(sharedMemberships, "Shared memberships must not be null.");
        paymentRecords = Objects.requireNonNull(sharedPaymentRecords, "Shared payment records must not be null.");
        membershipService = Objects.requireNonNull(
                sharedMembershipService, "Membership service must not be null.");
        paymentService = Objects.requireNonNull(
                sharedPaymentService, "Payment service must not be null.");
        bindTableData();
    }

    private void setupTableColumns() {
        membershipIdColumn.setCellValueFactory(cellData ->
                cellData.getValue().membershipIdProperty().asObject());
        memberColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(getMemberDisplay(cellData.getValue().getMemberId())));
        startDateColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getStartDate()));
        endDateColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getEndDate()));
        feeColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getFee()));
        enabledColumn.setCellValueFactory(cellData ->
                cellData.getValue().enabledProperty());
        statusColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().getDerivedStatus()));

        startDateColumn.setCellFactory(column -> createDateCell());
        endDateColumn.setCellFactory(column -> createDateCell());
        feeColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal fee, boolean empty) {
                super.updateItem(fee, empty);
                setText(empty || fee == null
                        ? null
                        : fee.stripTrailingZeros().toPlainString() + " VND");
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        enabledColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean enabled, boolean empty) {
                super.updateItem(enabled, empty);
                if (empty || enabled == null) {
                    setText(null);
                    return;
                }
                setText(enabled ? "Enabled" : "Disabled");
            }
        });
        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final Label badge = new Label();
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().setAll(
                        "Active".equals(status) ? "badge-active"
                                : "Expired".equals(status) ? "badge-expired" : "badge-inactive");
                setGraphic(badge);
            }
        });
        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button renewButton = new Button("Renew");
            private final Button toggleButton = new Button();
            private final HBox buttons = new HBox(6.0, renewButton, toggleButton);
            {
                renewButton.getStyleClass().setAll("secondary-button");
                toggleButton.getStyleClass().setAll("secondary-button");
                renewButton.setOnAction(event -> {
                    Membership membership = getTableRow().getItem();
                    if (membership != null) {
                        openMembershipDialog(getMember(membership.getMemberId()), true);
                    }
                });
                toggleButton.setOnAction(event -> {
                    Membership membership = getTableRow().getItem();
                    if (membership != null) {
                        boolean enabled = !membership.isEnabled();
                        try {
                            membershipService.setMembershipEnabled(
                                    membership.getMembershipId(), enabled);
                            membership.setEnabled(enabled);
                            membershipTable.refresh();
                            showBanner("Membership " + membership.getMembershipId()
                                    + (enabled ? " was enabled." : " was disabled."),
                                    "banner-success");
                            applyFilters();
                        } catch (SQLException | RuntimeException e) {
                            showBanner("Unable to update membership: " + e.getMessage(),
                                    "banner-error");
                        }
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                Membership membership = getTableRow().getItem();
                toggleButton.setText(membership.isEnabled() ? "Disable" : "Enable");
                setGraphic(buttons);
            }
        });
    }

    private void setupMembershipRowClick() {
        membershipTable.setRowFactory(table -> {
            TableRow<Membership> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() != MouseButton.PRIMARY
                        || event.getClickCount() != 1
                        || row.isEmpty()
                        || isActionsColumnClick(event.getTarget())) {
                    return;
                }
                showMemberDetails(row.getItem());
            });
            return row;
        });
    }

    private boolean isActionsColumnClick(Object target) {
        if (!(target instanceof Node)) {
            return false;
        }
        Node node = (Node) target;
        while (node != null) {
            if (node instanceof TableCell<?, ?> cell) {
                return cell.getTableColumn() == actionsColumn;
            }
            node = node.getParent();
        }
        return false;
    }

    private void showMemberDetails(Membership membership) {
        Member member = getMember(membership.getMemberId());
        Window owner = membershipTable.getScene() == null
                ? null
                : membershipTable.getScene().getWindow();
        if (member == null) {
            AlertUtil.showWarning(
                    owner,
                    "Member Details Unavailable",
                    "Member " + membership.getMemberId() + " could not be found.");
            return;
        }

        URL resource = getClass().getResource(
                "/views/frontdesk/MemberContactDetailsDialog.fxml");
        URL stylesheet = getClass().getResource("/css/app.css");
        if (resource == null || stylesheet == null) {
            showBanner("Unable to open member details.", "banner-error");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            MemberContactDetailsDialogController dialogController = loader.getController();
            dialogController.setMember(member);

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            if (owner != null) {
                dialogStage.initOwner(owner);
            }
            dialogStage.setTitle("Member Contact Details");
            dialogStage.setResizable(false);
            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open member contact details dialog.", e);
            showBanner("Unable to open member details.", "banner-error");
        }
    }

    private TableCell<Membership, LocalDate> createDateCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : DATE_FORMATTER.format(date));
            }
        };
    }

    private void bindTableData() {
        filteredMemberships = new FilteredList<>(memberships, membership -> true);
        SortedList<Membership> sortedMemberships = new SortedList<>(filteredMemberships);
        sortedMemberships.comparatorProperty().bind(membershipTable.comparatorProperty());
        membershipTable.setItems(sortedMemberships);
        updateMembershipCount();
    }

    @FXML
    private void handleCreateMembership() {
        openMembershipDialog(null, false);
    }

    @FXML
    private void handleSearch() {
        focusedMembershipId = null;
        applyFilters();
    }

    @FXML
    private void handleReset() {
        focusedMembershipId = null;
        searchField.clear();
        statusFilterComboBox.setValue(ALL_STATUSES);
        applyFilters();
    }

    public void showMembership(long membershipId) {
        int targetId = Math.toIntExact(membershipId);
        if (targetId <= 0) {
            throw new IllegalArgumentException("Membership ID must be positive.");
        }

        focusedMembershipId = targetId;
        searchField.setText(Integer.toString(targetId));
        statusFilterComboBox.setValue(ALL_STATUSES);
        applyFilters();

        Membership target = memberships.stream()
                .filter(membership -> membership.getMembershipId() == targetId)
                .findFirst()
                .orElse(null);
        if (target == null) {
            showBanner("Membership " + targetId + " is no longer available.", "banner-warning");
            return;
        }
        membershipTable.getSelectionModel().select(target);
        membershipTable.scrollTo(target);
    }

    private void applyFilters() {
        if (filteredMemberships == null) {
            return;
        }
        String query = SearchText.normalize(searchField.getText());
        String selectedStatus = statusFilterComboBox.getValue();
        filteredMemberships.setPredicate(membership -> {
            boolean matchesSearch = matchesFocusedMembership(membership, focusedMembershipId)
                    && (focusedMembershipId != null
                            || query.isEmpty()
                            || Integer.toString(membership.getMembershipId()).contains(query)
                            || Integer.toString(membership.getMemberId()).contains(query)
                            || SearchText.contains(
                                    getMemberDisplay(membership.getMemberId()), query));
            boolean matchesStatus = ALL_STATUSES.equals(selectedStatus)
                    || membership.getDerivedStatus().equalsIgnoreCase(selectedStatus);
            return matchesSearch && matchesStatus;
        });
        updateMembershipCount();
        if (filteredMemberships.isEmpty()) {
            showBanner("No memberships matched the current search and filter.", "banner-warning");
        } else {
            hideBanner();
        }
    }

    static boolean matchesFocusedMembership(Membership membership, Integer targetMembershipId) {
        return targetMembershipId == null
                || membership.getMembershipId() == targetMembershipId;
    }

    private void openMembershipDialog(Member memberToRenew, boolean renewal) {
        URL resource = getClass().getResource("/views/frontdesk/MembershipFormDialog.fxml");
        URL stylesheet = getClass().getResource("/css/app.css");
        if (resource == null || stylesheet == null) {
            showBanner("Unable to open the membership form.", "banner-error");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            MembershipFormDialogController controller = loader.getController();
            if (renewal) {
                controller.setupForRenew(memberToRenew, members, memberships);
            } else {
                controller.setupForCreate(members, memberships);
            }

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            Window owner = membershipTable.getScene().getWindow();
            dialogStage.initOwner(owner);
            dialogStage.setTitle(renewal ? "Renew Membership" : "Create Membership");
            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            sizeAndCenterDialog(dialogStage, owner);
            dialogStage.showAndWait();

            if (controller.isSaved()) {
                Membership draftMembership = Objects.requireNonNull(
                        controller.getResultMembership(),
                        "Saved membership result must not be null.");
                com.gym.app.domain.Membership created = membershipService.createMembershipWithPayment(
                        draftMembership.getMemberId(),
                        draftMembership.getStartDate(),
                        draftMembership.getEndDate(),
                        draftMembership.getFee());
                Membership createdMembership = DatabaseModelMapper.toUi(created);
                PaymentRecord createdPayment = DatabaseModelMapper.toUi(
                        paymentService.findByMembershipId(created.membershipId())
                                .orElseThrow(() -> new IllegalStateException(
                                        "The membership was saved but its payment record was not found.")));
                memberships.add(createdMembership);
                paymentRecords.add(createdPayment);
                membershipTable.refresh();
                applyFilters();
                showBanner(renewal
                                ? "Membership renewed and payment recorded successfully."
                                : "Membership created and payment recorded successfully.",
                        "banner-success");
                openReceiptDialog(createdMembership, createdPayment);
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open membership form.", e);
            showBanner("Unable to open the membership form.", "banner-error");
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to create membership and payment.", e);
            showBanner("Unable to create membership and payment: " + e.getMessage(),
                    "banner-error");
        }
    }

    private void openReceiptDialog(Membership membership, PaymentRecord payment) {
        URL dialogResource = getClass().getResource("/views/frontdesk/PaymentDetailsDialog.fxml");
        URL stylesheet = getClass().getResource("/css/app.css");
        if (dialogResource == null || stylesheet == null) {
            return;
        }
        Member member = getMember(membership.getMemberId());
        String memberName = member != null
                ? member.getFullName()
                : "Member " + membership.getMemberId();
        try {
            FXMLLoader loader = new FXMLLoader(dialogResource);
            Parent root = loader.load();
            PaymentDetailsDialogController dialogController = loader.getController();
            dialogController.setPayment(payment, memberName);

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(membershipTable.getScene().getWindow());
            dialogStage.setTitle("Payment Receipt");
            dialogStage.setResizable(false);
            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to open PaymentDetailsDialog.fxml.", e);
        }
    }

    private static void sizeAndCenterDialog(Stage dialogStage, Window owner) {
        Rectangle2D ownerBounds = new Rectangle2D(
                owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight());
        Rectangle2D screenBounds = Screen.getScreensForRectangle(
                        ownerBounds.getMinX(),
                        ownerBounds.getMinY(),
                        ownerBounds.getWidth(),
                        ownerBounds.getHeight())
                .stream()
                .findFirst()
                .orElse(Screen.getPrimary())
                .getVisualBounds();
        double width = Math.min(600.0, screenBounds.getWidth() - 32.0);
        double height = Math.min(720.0, screenBounds.getHeight() - 32.0);
        dialogStage.setMinWidth(Math.min(520.0, width));
        dialogStage.setMinHeight(Math.min(600.0, height));
        dialogStage.setWidth(width);
        dialogStage.setHeight(height);
        dialogStage.setResizable(true);
        dialogStage.setOnShown(event -> {
            double x = owner.getX() + (owner.getWidth() - dialogStage.getWidth()) / 2.0;
            double y = owner.getY() + (owner.getHeight() - dialogStage.getHeight()) / 2.0;
            dialogStage.setX(Math.max(
                    screenBounds.getMinX(),
                    Math.min(x, screenBounds.getMaxX() - dialogStage.getWidth())));
            dialogStage.setY(Math.max(
                    screenBounds.getMinY(),
                    Math.min(y, screenBounds.getMaxY() - dialogStage.getHeight())));
        });
    }

    private Member getMember(int memberId) {
        for (Member member : members) {
            if (member.getMemberId() == memberId) {
                return member;
            }
        }
        return null;
    }

    private String getMemberDisplay(int memberId) {
        Member member = getMember(memberId);
        return member == null
                ? Integer.toString(memberId)
                : member.getMemberId() + " - " + member.getFullName();
    }

    private void updateMembershipCount() {
        int shown = filteredMemberships == null ? 0 : filteredMemberships.size();
        int total = memberships == null ? 0 : memberships.size();
        membershipCountLabel.setText("Showing " + shown + " of " + total + " memberships");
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
}