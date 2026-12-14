package com.gym.app.controllers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import com.gym.app.models.AlertItemDTO;
import com.gym.app.models.AlertItemDTO.Category;
import com.gym.app.models.AlertItemDTO.Severity;
import com.gym.app.services.IDashboardService;
import com.gym.app.database.DatabaseConnection;
import com.gym.app.repository.JdbcMemberRepository;
import com.gym.app.repository.JdbcMembershipRepository;
import com.gym.app.services.MemberService;
import com.gym.app.services.MembershipExpiryDashboardService;
import com.gym.app.services.MembershipService;
import com.gym.app.utils.SessionContext;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class DashboardController {

    private static final Logger LOGGER = Logger.getLogger(DashboardController.class.getName());
    private static final String SEVERITY_ALL = "All Severities";
    private static final String ACTIVE_CARD_STYLE = "alert-summary-card-active";

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME_ONLY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Header Bar Controls
    @FXML
    private Label welcomeTitleLabel;

    @FXML
    private Label lastUpdatedLabel;

    @FXML
    private Button refreshButton;

    @FXML
    private Label feedbackBanner;

    // Interactive Alert Summary Cards
    @FXML
    private VBox membershipCard;

    @FXML
    private Label membershipCountLabel;

    @FXML
    private Label membershipMetaLabel;

    @FXML
    private VBox allAlertsCard;

    @FXML
    private Label totalAlertsCountLabel;

    @FXML
    private Label allAlertsMetaLabel;

    // Notifications & Actionable Alerts Feed
    @FXML
    private Label activeCategoryBadge;

    @FXML
    private Label alertFeedCountLabel;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> severityFilterComboBox;

    @FXML
    private Button allAlertsToggleButton;

    @FXML
    private TableView<AlertItemDTO> alertsTable;

    @FXML
    private TableColumn<AlertItemDTO, String> alertIdColumn;

    @FXML
    private TableColumn<AlertItemDTO, Category> categoryColumn;

    @FXML
    private TableColumn<AlertItemDTO, String> targetIdColumn;

    @FXML
    private TableColumn<AlertItemDTO, String> titleColumn;

    @FXML
    private TableColumn<AlertItemDTO, String> detailColumn;

    @FXML
    private TableColumn<AlertItemDTO, LocalDate> dueDateColumn;

    @FXML
    private TableColumn<AlertItemDTO, Severity> severityColumn;

    @FXML
    private TableColumn<AlertItemDTO, Void> actionColumn;

    private final IDashboardService dashboardService;
    private final ObservableList<AlertItemDTO> masterAlertList = FXCollections.observableArrayList();
    private FilteredList<AlertItemDTO> filteredAlertList;

    private MainLayoutController mainLayoutController;
    private Category selectedCategoryFilter;

    public DashboardController() {
        this(createDatabaseDashboardService());
    }

    public DashboardController(IDashboardService dashboardService) {
        this.dashboardService = Objects.requireNonNull(dashboardService, "Dashboard service must not be null.");
    }

    private static IDashboardService createDatabaseDashboardService() {
        DatabaseConnection connection = new DatabaseConnection();
        return new MembershipExpiryDashboardService(
                new MemberService(new JdbcMemberRepository(connection)),
                new MembershipService(new JdbcMembershipRepository(connection)));
    }

    /**
     * Injects the parent {@link MainLayoutController} to enable click-through
     * navigation
     * from alert rows to Memberships.
     */
    public void setMainLayoutController(MainLayoutController mainLayoutController) {
        this.mainLayoutController = mainLayoutController;
    }

    @FXML
    public void initialize() {
        bindWelcomeHeader();
        configureFilterControls();
        setupTableColumns();
        bindTablePipeline();
        bindInstantFilterListeners();
        loadAlertsFromService(false);
    }

    private void bindWelcomeHeader() {
        String displayName = SessionContext.getCurrentDisplayName();
        String ownerName = (displayName == null || displayName.isBlank()) ? "Gym Owner" : displayName.trim();
        welcomeTitleLabel.setText("Welcome back, " + ownerName);
    }

    private void configureFilterControls() {
        severityFilterComboBox.getItems().setAll(
                SEVERITY_ALL,
                Severity.OVERDUE.getDisplayName(),
                Severity.WARNING.getDisplayName());
        severityFilterComboBox.setValue(SEVERITY_ALL);
    }

    private void setupTableColumns() {
        alertIdColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().alertId()));
        categoryColumn.setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().category()));
        targetIdColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().targetId()));
        titleColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().title()));
        detailColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(displayOrDash(cellData.getValue().detailText())));
        dueDateColumn.setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().dueDate()));
        severityColumn.setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().severity()));

        categoryColumn.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(Category category, boolean empty) {
                super.updateItem(category, empty);
                if (empty || category == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(category.getDisplayName());
                badge.getStyleClass().setAll(categoryBadgeStyle(category));
                setGraphic(badge);
                setText(null);
            }
        });

        dueDateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : DATE_FORMATTER.format(date));
            }
        });

        severityColumn.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(Severity severity, boolean empty) {
                super.updateItem(severity, empty);
                if (empty || severity == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(severity.getDisplayName());
                badge.getStyleClass().setAll(
                        severity == Severity.OVERDUE ? "badge-expired" : "badge-inactive");
                setGraphic(badge);
                setText(null);
            }
        });

        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button resolveButton = new Button("Resolve / View");

            {
                resolveButton.getStyleClass().setAll("secondary-button", "compact-action-button");
                resolveButton.setMinWidth(Region.USE_PREF_SIZE);
                resolveButton.setOnAction(event -> {
                    AlertItemDTO alert = getTableRow() == null ? null : getTableRow().getItem();
                    if (alert != null) {
                        alertsTable.getSelectionModel().select(alert);
                        handleResolveAlert(alert);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                AlertItemDTO alert = empty || getTableRow() == null ? null : getTableRow().getItem();
                if (alert == null) {
                    setGraphic(null);
                } else {
                    setAlignment(Pos.CENTER_LEFT);
                    setGraphic(resolveButton);
                }
            }
        });

        alertsTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    private void bindTablePipeline() {
        filteredAlertList = new FilteredList<>(masterAlertList, alert -> true);
        SortedList<AlertItemDTO> sortedAlertList = new SortedList<>(filteredAlertList);
        sortedAlertList.comparatorProperty().bind(alertsTable.comparatorProperty());

        alertsTable.setItems(sortedAlertList);
        masterAlertList.addListener((ListChangeListener<AlertItemDTO>) change -> {
            updateSummaryCards();
            updateFeedCount();
        });
    }

    private void bindInstantFilterListeners() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        severityFilterComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    // Manual Refresh Action
    @FXML
    private void handleRefresh() {
        loadAlertsFromService(true);
    }

    // Interactive Summary Card Handlers
    @FXML
    private void handleFilterMembershipExpiry() {
        toggleCategoryFilter(Category.MEMBERSHIP_EXPIRY);
    }

    @FXML
    private void handleShowAllAlerts() {
        selectedCategoryFilter = null;
        updateSummaryCardSelectionStyles();
        applyFilters();
    }

    @FXML
    private void handleResetFilters() {
        selectedCategoryFilter = null;
        searchField.clear();
        severityFilterComboBox.setValue(SEVERITY_ALL);
        alertsTable.getSelectionModel().clearSelection();
        updateSummaryCardSelectionStyles();
        applyFilters();
        hideBanner();
    }

    private void toggleCategoryFilter(Category category) {
        selectedCategoryFilter = (selectedCategoryFilter == category) ? null : category;
        updateSummaryCardSelectionStyles();
        applyFilters();
    }

    private void loadAlertsFromService(boolean manualRefresh) {
        List<AlertItemDTO> fetchedAlerts;
        try {
            fetchedAlerts = dashboardService.getActiveAlerts();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(java.util.logging.Level.SEVERE, "Unable to load dashboard alerts.", e);
            masterAlertList.clear();
            showBanner("Unable to load dashboard alerts: " + e.getMessage(), "banner-error");
            lastUpdatedLabel.setText("-");
            return;
        }

        // Deduplicate by alertId (case-insensitive) and filter out null records safely
        Map<String, AlertItemDTO> deduplicated = new LinkedHashMap<>();
        if (fetchedAlerts != null) {
            for (AlertItemDTO item : fetchedAlerts) {
                if (item != null) {
                    deduplicated.putIfAbsent(item.alertId().toUpperCase(Locale.ROOT), item);
                }
            }
        }

        alertsTable.getSelectionModel().clearSelection();
        masterAlertList.setAll(deduplicated.values());

        LocalDateTime now = LocalDateTime.now();
        lastUpdatedLabel.setText(TIMESTAMP_FORMATTER.format(now));

        updateSummaryCards();
        updateSummaryCardSelectionStyles();
        applyFilters();

        if (manualRefresh) {
            showBanner(
                    "Alerts refreshed at " + TIME_ONLY_FORMATTER.format(now)
                            + " (" + masterAlertList.size() + " active alerts loaded).",
                    "banner-success");
        }
    }

    private void applyFilters() {
        if (filteredAlertList == null) {
            return;
        }

        String normalizedQuery = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedSeverity = severityFilterComboBox.getValue() == null
                ? SEVERITY_ALL
                : severityFilterComboBox.getValue();

        filteredAlertList.setPredicate(alert -> {
            if (alert == null) {
                return false;
            }

            boolean matchesCategory = selectedCategoryFilter == null
                    || alert.category() == selectedCategoryFilter;
            if (!matchesCategory) {
                return false;
            }

            boolean matchesSeverity = SEVERITY_ALL.equalsIgnoreCase(selectedSeverity)
                    || alert.severity().getDisplayName().equalsIgnoreCase(selectedSeverity);
            if (!matchesSeverity) {
                return false;
            }

            if (normalizedQuery.isEmpty()) {
                return true;
            }

            return containsIgnoreCase(alert.alertId(), normalizedQuery)
                    || containsIgnoreCase(alert.targetId(), normalizedQuery)
                    || containsIgnoreCase(alert.title(), normalizedQuery)
                    || containsIgnoreCase(alert.detailText(), normalizedQuery)
                    || containsIgnoreCase(alert.category().getDisplayName(), normalizedQuery);
        });

        updateFeedCount();

        if (filteredAlertList.isEmpty()
                && (selectedCategoryFilter != null
                        || !normalizedQuery.isEmpty()
                        || !SEVERITY_ALL.equalsIgnoreCase(selectedSeverity))) {
            showBanner("No alerts matched the active category, severity, or keyword filter.", "banner-warning");
        } else if (feedbackBanner.isVisible() && feedbackBanner.getStyleClass().contains("banner-warning")) {
            hideBanner();
        }
    }

    private void updateSummaryCards() {
        long membershipTotal = countByCategory(Category.MEMBERSHIP_EXPIRY);
        long membershipOverdue = countByCategoryAndSeverity(Category.MEMBERSHIP_EXPIRY, Severity.OVERDUE);
        long membershipWarning = membershipTotal - membershipOverdue;
        membershipCountLabel.setText(Long.toString(membershipTotal));
        membershipMetaLabel.setText(membershipOverdue + " overdue · " + membershipWarning + " warning");

        int totalAlerts = masterAlertList.size();
        long totalOverdue = masterAlertList.stream().filter(alert -> alert.severity() == Severity.OVERDUE).count();
        long totalWarning = totalAlerts - totalOverdue;
        totalAlertsCountLabel.setText(Integer.toString(totalAlerts));
        allAlertsMetaLabel.setText(totalOverdue + " overdue · " + totalWarning + " warning");
    }

    private void updateSummaryCardSelectionStyles() {
        setCardActive(membershipCard, selectedCategoryFilter == Category.MEMBERSHIP_EXPIRY);
        setCardActive(allAlertsCard, selectedCategoryFilter == null);

        activeCategoryBadge.setText(selectedCategoryFilter == null
                ? "All Alerts"
                : selectedCategoryFilter.getDisplayName());

        if (allAlertsToggleButton != null) {
            allAlertsToggleButton.setDisable(selectedCategoryFilter == null);
        }
    }

    private void setCardActive(VBox card, boolean active) {
        if (card == null) {
            return;
        }
        if (active) {
            if (!card.getStyleClass().contains(ACTIVE_CARD_STYLE)) {
                card.getStyleClass().add(ACTIVE_CARD_STYLE);
            }
        } else {
            card.getStyleClass().remove(ACTIVE_CARD_STYLE);
        }
    }

    /**
     * Click-Through Navigation: routes the Owner via {@link MainLayoutController}
     * directly to Memberships, Payments, or Equipment to resolve the selected
     * alert.
     */
    private void handleResolveAlert(AlertItemDTO alert) {
        if (alert == null) {
            return;
        }

        if (mainLayoutController == null) {
            LOGGER.warning("MainLayoutController was not injected into DashboardController; cannot route alert "
                    + alert.alertId());
            showBanner("Navigation shell is unavailable in standalone mode (Target: "
                    + alert.targetId() + ").", "banner-warning");
            return;
        }

        long membershipId;
        try {
            membershipId = Long.parseLong(alert.targetId());
        } catch (NumberFormatException e) {
            LOGGER.warning("Membership expiry alert has an invalid target ID: " + alert.targetId());
            showBanner("Unable to open this membership. Refresh the dashboard and try again.",
                    "banner-warning");
            return;
        }
        if (membershipId <= 0) {
            LOGGER.warning("Membership expiry alert has a non-positive target ID: " + alert.targetId());
            showBanner("Unable to open this membership. Refresh the dashboard and try again.",
                    "banner-warning");
            return;
        }

        try {
            mainLayoutController.navigateToMembership(membershipId);
        } catch (ArithmeticException e) {
            LOGGER.warning("Membership expiry alert target ID is outside the supported range: "
                    + alert.targetId());
            showBanner("Unable to open this membership. Refresh the dashboard and try again.",
                    "banner-warning");
        }
    }

    private long countByCategory(Category category) {
        return masterAlertList.stream()
                .filter(alert -> alert.category() == category)
                .count();
    }

    private long countByCategoryAndSeverity(Category category, Severity severity) {
        return masterAlertList.stream()
                .filter(alert -> alert.category() == category && alert.severity() == severity)
                .count();
    }

    private void updateFeedCount() {
        int shown = filteredAlertList == null ? 0 : filteredAlertList.size();
        int total = masterAlertList.size();
        alertFeedCountLabel.setText("Showing " + shown + " of " + total + " alerts");
    }

    private static String categoryBadgeStyle(Category category) {
        return switch (category) {
            case MEMBERSHIP_EXPIRY -> "role-chip-staff";
        };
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

    private static String displayOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static boolean containsIgnoreCase(String value, String normalizedQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }
}