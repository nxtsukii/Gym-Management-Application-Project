package com.gym.app.controllers;

import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.EquipmentDraft;
import com.gym.app.domain.EquipmentMaintenanceRecord;
import com.gym.app.models.Equipment;
import com.gym.app.repository.JdbcEquipmentRepository;
import com.gym.app.services.EquipmentService;
import com.gym.app.utils.AlertUtil;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Window;

public class EquipmentController {

    private static final Logger LOGGER = Logger.getLogger(EquipmentController.class.getName());

    private static final String STATUS_ALL = "All";
    private static final String STATUS_OPERATING = "Operating";
    private static final String STATUS_UNDER_MAINTENANCE = "Under Maintenance";

    private static final String ID_ASSIGNED_ON_CREATE = "Assigned when saved";
    private static final String ERROR_STYLE_CLASS = "input-field-error";
    private static final String APP_STYLESHEET = "/css/app.css";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_CATEGORY_LENGTH = 60;
    private static final int MAX_LOCATION_LENGTH = 120;
    private static final int MIN_INTERVAL_MONTHS = 1;
    private static final int MAX_INTERVAL_MONTHS = 65_535;
    private static final int DUE_SOON_WARNING_DAYS = EquipmentService.MAINTENANCE_WARNING_DAYS;

    private enum FormMode {
        NONE,
        CREATE,
        EDIT
    }

    // Top Filter Bar Controls
    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> statusFilterComboBox;

    @FXML
    private Label feedbackBanner;

    // Left / Center Inventory TableView
    @FXML
    private Label equipmentCountLabel;

    @FXML
    private TableView<Equipment> equipmentTable;

    @FXML
    private TableColumn<Equipment, Long> idColumn;

    @FXML
    private TableColumn<Equipment, String> nameColumn;

    @FXML
    private TableColumn<Equipment, String> categoryColumn;

    @FXML
    private TableColumn<Equipment, String> locationColumn;

    @FXML
    private TableColumn<Equipment, LocalDate> lastServicedColumn;

    @FXML
    private TableColumn<Equipment, LocalDate> nextMaintenanceColumn;

    @FXML
    private TableColumn<Equipment, String> statusColumn;

    // Right-Side Asset Details & CRUD Form
    @FXML
    private Label formModeBadge;

    @FXML
    private Button newEquipmentButton;

    @FXML
    private VBox emptyFormBox;

    @FXML
    private TabPane assetDetailTabPane;

    @FXML
    private Tab assetDetailsTab;

    @FXML
    private Tab maintenanceLogTab;

    @FXML
    private ScrollPane formScrollPane;

    @FXML
    private TextField formEquipmentIdField;

    @FXML
    private TextField formRegisteredOnField;

    @FXML
    private TextField formNameField;

    @FXML
    private Label nameErrorLabel;

    @FXML
    private ComboBox<String> formCategoryComboBox;

    @FXML
    private Label categoryErrorLabel;

    @FXML
    private ComboBox<String> formStatusComboBox;

    @FXML
    private Label statusErrorLabel;

    @FXML
    private TextField formLocationField;

    @FXML
    private Label locationErrorLabel;

    @FXML
    private DatePicker formPurchaseDatePicker;

    @FXML
    private Label purchaseDateErrorLabel;

    @FXML
    private CheckBox maintenanceRequiredCheckBox;

    @FXML
    private VBox maintenanceScheduleContainer;

    @FXML
    private TextField formMaintenanceIntervalField;

    @FXML
    private Label maintenanceIntervalErrorLabel;

    @FXML
    private DatePicker formNextMaintenancePicker;

    @FXML
    private Label nextMaintenanceErrorLabel;

    // Inline due-date override button wired to
    // equipmentService.overrideNextMaintenanceDate(id, date)
    @FXML
    private Button overrideNextDateButton;

    @FXML
    private Label scheduleWarningBanner;

    @FXML
    private TextArea formNotesArea;

    @FXML
    private Label formValidationLabel;

    @FXML
    private Button clearFormButton;

    @FXML
    private Button saveButton;

    // Quick status action button wired to equipmentService.markUnderMaintenance(id)
    @FXML
    private Button markUnderMaintenanceButton;

    @FXML
    private Button retireButton;

    // Log / Schedule Maintenance Tab Controls
    @FXML
    private ScrollPane maintenanceScrollPane;

    @FXML
    private Label maintAssetIdLabel;

    @FXML
    private Label maintAssetNameLabel;

    @FXML
    private Label maintCurrentStatusBadge;

    @FXML
    private Label maintCurrentLastDateLabel;

    @FXML
    private Label maintCurrentNextDateLabel;

    // Opens a DatePicker dialog wired to
    // equipmentService.overrideNextMaintenanceDate(id, date)
    @FXML
    private Button maintOverrideDueDateButton;

    // Informational banner shown when routine tracking is toggled off while keeping
    // history visible
    @FXML
    private Label maintTrackingDisabledBanner;

    // Wraps maintenance completion inputs so they can be disabled independently
    // from the history table
    @FXML
    private VBox maintCompletionFormContainer;

    @FXML
    private DatePicker maintDatePicker;

    @FXML
    private Label maintDateErrorLabel;

    @FXML
    private DatePicker maintNextDatePicker;

    @FXML
    private Label maintNextDateErrorLabel;

    @FXML
    private TextArea maintNotesArea;

    @FXML
    private Label maintNotesErrorLabel;

    @FXML
    private Label maintValidationLabel;

    @FXML
    private Button clearMaintFormButton;

    @FXML
    private Button logMaintenanceButton;

    @FXML
    private TableView<EquipmentMaintenanceRecord> maintenanceHistoryTable;

    @FXML
    private TableColumn<EquipmentMaintenanceRecord, LocalDate> maintenanceHistoryDateColumn;

    @FXML
    private TableColumn<EquipmentMaintenanceRecord, String> maintenanceHistoryNotesColumn;

    private final EquipmentService equipmentService;
    private final ObservableList<Equipment> masterEquipmentList = FXCollections.observableArrayList();
    private final ObservableList<EquipmentMaintenanceRecord> maintenanceHistory = FXCollections.observableArrayList();
    private FilteredList<Equipment> filteredEquipmentList;

    private FormMode currentMode = FormMode.NONE;
    private Equipment selectedEquipment;
    private boolean populatingForm;

    public EquipmentController() {
        this(createDatabaseEquipmentService());
    }

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = Objects.requireNonNull(
                equipmentService, "Equipment service must not be null.");
    }

    private static EquipmentService createDatabaseEquipmentService() {
        return new EquipmentService(new JdbcEquipmentRepository(new DatabaseConnection()));
    }

    @FXML
    public void initialize() {
        configureFilterControls();
        configureFormControls();
        setupTableColumns();
        bindTablePipeline();
        bindSelectionListener();
        bindInstantFilterListeners();
        bindValidationClearListeners();
        loadActiveEquipmentFromDatabase();
        enterEmptyState();
    }

    private void loadActiveEquipmentFromDatabase() {
        try {
            List<com.gym.app.domain.Equipment> activeEquipment = equipmentService.findAllActiveEquipment();
            masterEquipmentList.setAll(activeEquipment.stream()
                    .map(DatabaseModelMapper::toUi)
                    .toList());
            updateEquipmentCount();
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Unable to load equipment inventory from the database.", e);
            masterEquipmentList.clear();
            updateEquipmentCount();
            String message = "Unable to load equipment inventory: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Database Error", message);
        }
    }

    private void configureFilterControls() {
        statusFilterComboBox.getItems().setAll(
                STATUS_ALL,
                STATUS_OPERATING,
                STATUS_UNDER_MAINTENANCE);
        statusFilterComboBox.setValue(STATUS_ALL);
    }

    private void configureFormControls() {
        formCategoryComboBox.getItems().setAll(
                "Cardio",
                "Strength",
                "Free Weights",
                "Cable & Functional",
                "Mobility & Core");

        formStatusComboBox.getItems().setAll(
                STATUS_OPERATING,
                STATUS_UNDER_MAINTENANCE);

        // Restrict maintenance interval input to digits only (1..65535 validated on
        // save/preview)
        UnaryOperator<TextFormatter.Change> digitsOnlyFilter = change -> change.getControlNewText()
                .matches("\\d{0,5}") ? change : null;
        formMaintenanceIntervalField.setTextFormatter(new TextFormatter<>(digitsOnlyFilter));
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().getEquipmentId()));
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        categoryColumn.setCellValueFactory(cellData -> cellData.getValue().categoryProperty());
        locationColumn.setCellValueFactory(cellData -> cellData.getValue().locationZoneProperty());
        lastServicedColumn.setCellValueFactory(cellData -> cellData.getValue().lastMaintenanceDateProperty());
        nextMaintenanceColumn.setCellValueFactory(cellData -> cellData.getValue().nextMaintenanceDateProperty());
        statusColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(
                cellData.getValue().getEffectiveStatus(LocalDate.now())));
        maintenanceHistoryDateColumn
                .setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().completedOn()));
        maintenanceHistoryDateColumn.setCellFactory(col -> createDateCell());
        maintenanceHistoryNotesColumn
                .setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().notes()));
        maintenanceHistoryNotesColumn.setCellFactory(column -> new TableCell<>() {
            private final Label notesLabel = new Label();

            {
                notesLabel.setWrapText(true);
                notesLabel.maxWidthProperty().bind(widthProperty().subtract(12));
                setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(String notes, boolean empty) {
                super.updateItem(notes, empty);
                if (empty || notes == null) {
                    setGraphic(null);
                } else {
                    notesLabel.setText(notes);
                    setGraphic(notesLabel);
                }
            }
        });
        maintenanceHistoryTable.setItems(maintenanceHistory);
        maintenanceHistoryTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        maintenanceHistoryTable.setPlaceholder(new Label("No maintenance records yet."));

        // Format Last Serviced LocalDate cleanly while preserving chronological sorting
        lastServicedColumn.setCellFactory(col -> createDateCell());

        // Render Next Maintenance Date with Due Soon (<= 14 days) / Overdue warning
        // indicator
        nextMaintenanceColumn.setCellFactory(col -> new TableCell<>() {
            private final Label dateLabel = new Label();
            private final Label warningPill = new Label();
            private final HBox cellBox = new HBox(6.0, dateLabel, warningPill);

            {
                cellBox.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(LocalDate nextDate, boolean empty) {
                super.updateItem(nextDate, empty);
                Equipment rowItem = empty || getTableRow() == null ? null : getTableRow().getItem();
                if (empty || rowItem == null || !rowItem.isMaintenanceRequired() || nextDate == null) {
                    setGraphic(null);
                    setText(empty ? null : "-");
                    return;
                }

                LocalDate today = LocalDate.now();
                dateLabel.setText(DATE_FORMATTER.format(nextDate));

                if (!nextDate.isAfter(today)) {
                    warningPill.setText("Due / Overdue");
                    warningPill.getStyleClass().setAll("badge-expired");
                    warningPill.setVisible(true);
                    warningPill.setManaged(true);
                    setText(null);
                    setGraphic(cellBox);
                } else if (rowItem.isDueSoon(today, DUE_SOON_WARNING_DAYS)) {
                    long daysLeft = ChronoUnit.DAYS.between(today, nextDate);
                    warningPill.setText("Due Soon (" + daysLeft + "d)");
                    warningPill.getStyleClass().setAll("badge-inactive");
                    warningPill.setVisible(true);
                    warningPill.setManaged(true);
                    setText(null);
                    setGraphic(cellBox);
                } else {
                    setGraphic(null);
                    setText(DATE_FORMATTER.format(nextDate));
                }
            }
        });

        // Custom TableCell factory rendering semantic status pills for effective status
        statusColumn.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(status);
                applyStatusBadgeStyle(badge, status);
                setGraphic(badge);
                setText(null);
            }
        });

        equipmentTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    private <T> TableCell<T, LocalDate> createDateCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(date == null ? "-" : DATE_FORMATTER.format(date));
                }
            }
        };
    }

    // Wires ObservableList -> FilteredList -> SortedList and binds TableView
    // comparator
    private void bindTablePipeline() {
        filteredEquipmentList = new FilteredList<>(masterEquipmentList, item -> true);

        SortedList<Equipment> sortedEquipmentList = new SortedList<>(filteredEquipmentList);
        sortedEquipmentList.comparatorProperty().bind(equipmentTable.comparatorProperty());

        equipmentTable.setItems(sortedEquipmentList);
        updateEquipmentCount();

        masterEquipmentList.addListener((ListChangeListener<Equipment>) change -> updateEquipmentCount());
    }

    // Evaluates keyword and effective status filters immediately on user input
    private void bindInstantFilterListeners() {
        searchField.textProperty().addListener((obs, oldQuery, newQuery) -> applyFilters());
        statusFilterComboBox.valueProperty().addListener((obs, oldStatus, newStatus) -> applyFilters());
    }

    // Syncs TableView row selection into the right-hand Edit / Retire form
    private void bindSelectionListener() {
        equipmentTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSelection, newSelection) -> {
                    if (newSelection != null) {
                        enterEditMode(newSelection);
                    } else if (currentMode == FormMode.EDIT) {
                        enterEmptyState();
                    }
                });
    }

    // Automatically clears inline field error highlights and updates live schedule
    // previews
    private void bindValidationClearListeners() {
        formNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formNameField, nameErrorLabel);
            hideFormValidation();
        });

        formCategoryComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formCategoryComboBox, categoryErrorLabel);
            hideFormValidation();
        });

        formStatusComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formStatusComboBox, statusErrorLabel);
            hideFormValidation();
        });

        formLocationField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formLocationField, locationErrorLabel);
            hideFormValidation();
        });

        formPurchaseDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formPurchaseDatePicker, purchaseDateErrorLabel);
            hideFormValidation();
        });

        formMaintenanceIntervalField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formMaintenanceIntervalField, maintenanceIntervalErrorLabel);
            hideFormValidation();
            if (!populatingForm && maintenanceRequiredCheckBox.isSelected()) {
                recalculateNextMaintenanceFromInterval();
            }
        });

        formNextMaintenancePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel);
            hideFormValidation();
            if (!populatingForm && maintenanceRequiredCheckBox.isSelected()) {
                syncEffectiveStatusAndWarningWithNextDate(newVal);
            }
        });

        formNotesArea.textProperty().addListener((obs, oldVal, newVal) -> hideFormValidation());

        maintDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(maintDatePicker, maintDateErrorLabel);
            clearFieldError(maintNextDatePicker, maintNextDateErrorLabel);
            hideMaintenanceValidation();
        });

        maintNextDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(maintNextDatePicker, maintNextDateErrorLabel);
            hideMaintenanceValidation();
        });

        maintNotesArea.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(maintNotesArea, maintNotesErrorLabel);
            hideMaintenanceValidation();
        });
    }

    private void applyFilters() {
        if (filteredEquipmentList == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        String rawQuery = searchField.getText() == null ? "" : searchField.getText().trim();
        String normalizedQuery = rawQuery.toLowerCase(Locale.ROOT);
        String selectedStatus = statusFilterComboBox.getValue() == null
                ? STATUS_ALL
                : statusFilterComboBox.getValue();

        filteredEquipmentList.setPredicate(item -> {
            if (item == null) {
                return false;
            }

            String effectiveStatus = item.getEffectiveStatus(today);
            boolean matchesStatus = STATUS_ALL.equalsIgnoreCase(selectedStatus)
                    || (effectiveStatus != null
                            && effectiveStatus.trim().equalsIgnoreCase(selectedStatus));

            if (!matchesStatus) {
                return false;
            }

            if (normalizedQuery.isEmpty()) {
                return true;
            }

            return Long.toString(item.getEquipmentId()).contains(normalizedQuery)
                    || containsIgnoreCase(item.getName(), normalizedQuery)
                    || containsIgnoreCase(item.getCategory(), normalizedQuery)
                    || containsIgnoreCase(item.getLocationZone(), normalizedQuery)
                    || containsIgnoreCase(item.getNotes(), normalizedQuery);
        });

        updateEquipmentCount();

        if (filteredEquipmentList.isEmpty()
                && (!normalizedQuery.isEmpty() || !STATUS_ALL.equalsIgnoreCase(selectedStatus))) {
            showBanner("No equipment assets matched the current search or status filter.", "banner-warning");
        } else if (feedbackBanner.isVisible() && feedbackBanner.getStyleClass().contains("banner-warning")) {
            hideBanner();
        }
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        statusFilterComboBox.setValue(STATUS_ALL);
        equipmentTable.getSelectionModel().clearSelection();
        enterEmptyState();
        hideBanner();
    }

    @FXML
    private void handleClearPurchaseDate() {
        formPurchaseDatePicker.setValue(null);
    }

    /**
     * Handles Track Routine Maintenance switch state transitions:
     * - Blocks disabling when the machine is currently Under Maintenance.
     * - When OFF: hides & clears interval and next due date, locks status to
     * Operating.
     * - When ON: displays interval & calculated next due date preview.
     */
    @FXML
    private void handleToggleMaintenanceRequired() {
        if (populatingForm) {
            return;
        }

        boolean enabling = maintenanceRequiredCheckBox.isSelected();
        LocalDate today = LocalDate.now();

        if (!enabling && currentMode == FormMode.EDIT && selectedEquipment != null) {
            boolean currentlyUnderMaintenance = STATUS_UNDER_MAINTENANCE
                    .equalsIgnoreCase(selectedEquipment.getEffectiveStatus(today))
                    || STATUS_UNDER_MAINTENANCE.equalsIgnoreCase(formStatusComboBox.getValue());
            if (currentlyUnderMaintenance) {
                populatingForm = true;
                try {
                    maintenanceRequiredCheckBox.setSelected(true);
                } finally {
                    populatingForm = false;
                }
                updateMaintenanceSwitchLabel(true);
                String message = "Complete maintenance or retire the equipment before disabling its schedule.";
                showFormValidation(message);
                AlertUtil.showError(resolveWindow(), "Schedule Locked", message);
                return;
            }
        }

        hideFormValidation();
        applyRoutineMaintenanceSwitchState(enabling);
    }

    private void applyRoutineMaintenanceSwitchState(boolean enabled) {
        updateMaintenanceSwitchLabel(enabled);
        maintenanceScheduleContainer.setVisible(enabled);
        maintenanceScheduleContainer.setManaged(enabled);

        if (!enabled) {
            clearFieldError(formMaintenanceIntervalField, maintenanceIntervalErrorLabel);
            clearFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel);
            populatingForm = true;
            try {
                formMaintenanceIntervalField.clear();
                formNextMaintenancePicker.setValue(null);
                formStatusComboBox.setValue(STATUS_OPERATING);
                formStatusComboBox.setDisable(true);
            } finally {
                populatingForm = false;
            }
            updateOverrideNextDateButtonState(false);
            hideScheduleWarningBanner();
            return;
        }

        // Routine maintenance enabled
        if (currentMode == FormMode.CREATE) {
            // New assets always start as Operating in JdbcEquipmentRepository.create(...)
            formStatusComboBox.setValue(STATUS_OPERATING);
            formStatusComboBox.setDisable(true);
            formNextMaintenancePicker.setDisable(true);
            updateOverrideNextDateButtonState(false);
        } else {
            formStatusComboBox.setDisable(false);
            formNextMaintenancePicker.setDisable(false);
            updateOverrideNextDateButtonState(
                    selectedEquipment != null && selectedEquipment.isMaintenanceRequired());
        }

        if (safeText(formMaintenanceIntervalField.getText()).isEmpty()) {
            populatingForm = true;
            try {
                formMaintenanceIntervalField.setText("3");
            } finally {
                populatingForm = false;
            }
        }
        recalculateNextMaintenanceFromInterval();
    }

    private void updateOverrideNextDateButtonState(boolean available) {
        if (overrideNextDateButton == null) {
            return;
        }
        overrideNextDateButton.setVisible(available);
        overrideNextDateButton.setManaged(available);
        overrideNextDateButton.setDisable(!available);
    }

    private void updateMarkUnderMaintenanceButtonState(Equipment asset) {
        if (markUnderMaintenanceButton == null) {
            return;
        }
        if (currentMode != FormMode.EDIT || asset == null) {
            markUnderMaintenanceButton.setVisible(false);
            markUnderMaintenanceButton.setManaged(false);
            markUnderMaintenanceButton.setDisable(true);
            markUnderMaintenanceButton.setTooltip(null);
            return;
        }

        markUnderMaintenanceButton.setVisible(true);
        markUnderMaintenanceButton.setManaged(true);

        LocalDate today = LocalDate.now();
        boolean isScheduled = asset.isMaintenanceRequired();
        boolean isOperating = STATUS_OPERATING.equalsIgnoreCase(asset.getEffectiveStatus(today));
        boolean canMarkUnderMaintenance = !asset.isRetired() && isScheduled && isOperating;

        markUnderMaintenanceButton.setDisable(!canMarkUnderMaintenance);
        if (!isScheduled) {
            markUnderMaintenanceButton.setTooltip(new Tooltip(
                    "Routine maintenance tracking is OFF. Unscheduled broken equipment must be retired."));
        } else if (!isOperating) {
            markUnderMaintenanceButton.setTooltip(new Tooltip(
                    "Asset is already Under Maintenance. Complete maintenance to return it to Operating."));
        } else {
            markUnderMaintenanceButton.setTooltip(new Tooltip(
                    "Set this active scheduled machine to Under Maintenance."));
        }
    }

    private void updateMaintenanceSwitchLabel(boolean enabled) {
        maintenanceRequiredCheckBox.setText(enabled ? "ON — Scheduled" : "OFF — No Schedule");
    }

    private void recalculateNextMaintenanceFromInterval() {
        Integer interval = parseValidIntervalMonths(formMaintenanceIntervalField.getText());
        if (interval == null) {
            populatingForm = true;
            try {
                formNextMaintenancePicker.setValue(null);
            } finally {
                populatingForm = false;
            }
            hideScheduleWarningBanner();
            return;
        }

        LocalDate baseRegisteredOn = getActiveRegisteredOn();
        LocalDate calculatedNext = baseRegisteredOn.plusMonths(interval);
        populatingForm = true;
        try {
            formNextMaintenancePicker.setValue(calculatedNext);
        } finally {
            populatingForm = false;
        }
        syncEffectiveStatusAndWarningWithNextDate(calculatedNext);
    }

    private void syncEffectiveStatusAndWarningWithNextDate(LocalDate nextDate) {
        if (!maintenanceRequiredCheckBox.isSelected() || nextDate == null) {
            hideScheduleWarningBanner();
            return;
        }

        LocalDate today = LocalDate.now();
        if (!nextDate.isAfter(today)) {
            formStatusComboBox.setValue(STATUS_UNDER_MAINTENANCE);
            formStatusComboBox.setDisable(true);
            showScheduleWarningBanner(
                    "Due / Overdue (" + DATE_FORMATTER.format(nextDate)
                            + "): Effective status is automatically set to Under Maintenance.",
                    "banner-warning");
        } else {
            if (currentMode == FormMode.EDIT) {
                formStatusComboBox.setDisable(false);
            }
            long daysUntilDue = ChronoUnit.DAYS.between(today, nextDate);
            if (daysUntilDue <= DUE_SOON_WARNING_DAYS) {
                showScheduleWarningBanner(
                        "Due Soon (≤14 days): Next routine maintenance is in "
                                + daysUntilDue + (daysUntilDue == 1 ? " day" : " days")
                                + " (" + DATE_FORMATTER.format(nextDate) + ").",
                        "banner-warning");
            } else {
                showScheduleWarningBanner(
                        "Scheduled: Next routine maintenance due on "
                                + DATE_FORMATTER.format(nextDate)
                                + " (in " + daysUntilDue + " days).",
                        "banner-info");
            }
        }
    }

    // Prepares the right-hand form for Add Asset
    @FXML
    private void handleNewEquipment() {
        equipmentTable.getSelectionModel().clearSelection();
        selectedEquipment = null;
        currentMode = FormMode.CREATE;

        clearAllFieldErrors();
        hideFormValidation();

        emptyFormBox.setManaged(false);
        emptyFormBox.setVisible(false);
        assetDetailTabPane.setManaged(true);
        assetDetailTabPane.setVisible(true);
        assetDetailTabPane.getSelectionModel().select(assetDetailsTab);
        maintenanceLogTab.setDisable(true);

        formModeBadge.setText("NEW ASSET");
        formModeBadge.getStyleClass().setAll("badge-active");
        saveButton.setText("Add Asset");

        updateMarkUnderMaintenanceButtonState(null);
        retireButton.setDisable(true);
        retireButton.setVisible(false);
        retireButton.setManaged(false);

        populatingForm = true;
        try {
            formEquipmentIdField.setText(ID_ASSIGNED_ON_CREATE);
            formRegisteredOnField.setText(DATE_FORMATTER.format(LocalDate.now()));
            clearEditableInputs();
            formCategoryComboBox.setValue("Cardio");
            formPurchaseDatePicker.setValue(LocalDate.now());
            maintenanceRequiredCheckBox.setSelected(false);
        } finally {
            populatingForm = false;
        }

        applyRoutineMaintenanceSwitchState(false);
        formNameField.requestFocus();
    }

    @FXML
    private void handleClearForm() {
        clearAllFieldErrors();
        hideFormValidation();
        clearEditableInputs();

        populatingForm = true;
        try {
            if (currentMode == FormMode.CREATE) {
                formRegisteredOnField.setText(DATE_FORMATTER.format(LocalDate.now()));
                formCategoryComboBox.setValue("Cardio");
                formPurchaseDatePicker.setValue(LocalDate.now());
                maintenanceRequiredCheckBox.setSelected(false);
            } else {
                formCategoryComboBox.setValue(null);
                formPurchaseDatePicker.setValue(null);
                if (selectedEquipment != null
                        && STATUS_UNDER_MAINTENANCE.equalsIgnoreCase(
                                selectedEquipment.getEffectiveStatus(LocalDate.now()))) {
                    maintenanceRequiredCheckBox.setSelected(true);
                } else {
                    maintenanceRequiredCheckBox.setSelected(false);
                }
            }
        } finally {
            populatingForm = false;
        }

        applyRoutineMaintenanceSwitchState(maintenanceRequiredCheckBox.isSelected());
        formNameField.requestFocus();
    }

    private void clearEditableInputs() {
        formNameField.clear();
        formLocationField.clear();
        formMaintenanceIntervalField.clear();
        formNotesArea.clear();
    }

    private void enterEmptyState() {
        currentMode = FormMode.NONE;
        selectedEquipment = null;
        clearAllFieldErrors();
        hideFormValidation();
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();
        maintenanceHistory.clear();
        hideScheduleWarningBanner();

        emptyFormBox.setManaged(true);
        emptyFormBox.setVisible(true);
        assetDetailTabPane.setManaged(false);
        assetDetailTabPane.setVisible(false);

        updateMarkUnderMaintenanceButtonState(null);
        retireButton.setDisable(true);
        retireButton.setVisible(false);
        retireButton.setManaged(false);

        formModeBadge.setText("NO SELECTION");
        formModeBadge.getStyleClass().setAll("badge-neutral");
    }

    // Populates the right-hand form for Edit Asset & Retire Asset
    private void enterEditMode(Equipment asset) {
        currentMode = FormMode.EDIT;
        selectedEquipment = asset;
        clearAllFieldErrors();
        hideFormValidation();

        LocalDate today = LocalDate.now();
        String effectiveStatus = asset.getEffectiveStatus(today);

        emptyFormBox.setManaged(false);
        emptyFormBox.setVisible(false);
        assetDetailTabPane.setManaged(true);
        assetDetailTabPane.setVisible(true);
        // Keep Maintenance & History tab enabled even if routine tracking is toggled
        // off
        // so past service records remain accessible
        maintenanceLogTab.setDisable(false);

        formModeBadge.setText("EDITING");
        formModeBadge.getStyleClass().setAll("role-chip-staff");
        saveButton.setText("Save Changes");

        updateMarkUnderMaintenanceButtonState(asset);
        retireButton.setDisable(false);
        retireButton.setVisible(true);
        retireButton.setManaged(true);

        populatingForm = true;
        try {
            formEquipmentIdField.setText(Long.toString(asset.getEquipmentId()));
            formRegisteredOnField.setText(DATE_FORMATTER.format(asset.getRegisteredOn()));
            formNameField.setText(safeText(asset.getName()));
            formCategoryComboBox.setValue(asset.getCategory());
            formLocationField.setText(safeText(asset.getLocationZone()));
            formPurchaseDatePicker.setValue(asset.getPurchaseDate());
            formNotesArea.setText(safeText(asset.getNotes()));

            boolean scheduled = asset.isMaintenanceRequired();
            maintenanceRequiredCheckBox.setSelected(scheduled);
            updateMaintenanceSwitchLabel(scheduled);
            maintenanceScheduleContainer.setVisible(scheduled);
            maintenanceScheduleContainer.setManaged(scheduled);
            updateOverrideNextDateButtonState(scheduled);

            if (scheduled) {
                formMaintenanceIntervalField.setText(asset.getMaintenanceIntervalMonths() == null
                        ? ""
                        : Integer.toString(asset.getMaintenanceIntervalMonths()));
                formNextMaintenancePicker.setValue(asset.getNextMaintenanceDate());
                formNextMaintenancePicker.setDisable(false);
                formStatusComboBox.setValue(effectiveStatus);
            } else {
                formMaintenanceIntervalField.clear();
                formNextMaintenancePicker.setValue(null);
                formStatusComboBox.setValue(STATUS_OPERATING);
                formStatusComboBox.setDisable(true);
            }
        } finally {
            populatingForm = false;
        }

        if (asset.isMaintenanceRequired()) {
            syncEffectiveStatusAndWarningWithNextDate(asset.getNextMaintenanceDate());
        } else {
            hideScheduleWarningBanner();
        }

        populateMaintenanceTab(asset);
    }

    // Populate Log / Schedule Maintenance tab snapshot and default inputs
    private void populateMaintenanceTab(Equipment asset) {
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();

        LocalDate today = LocalDate.now();
        String effectiveStatus = asset.getEffectiveStatus(today);
        boolean scheduled = asset.isMaintenanceRequired();

        maintAssetIdLabel.setText(Long.toString(asset.getEquipmentId()));
        maintAssetNameLabel.setText(safeText(asset.getName()));
        maintCurrentStatusBadge.setText(effectiveStatus);
        applyStatusBadgeStyle(maintCurrentStatusBadge, effectiveStatus);

        maintCurrentLastDateLabel.setText(asset.getLastMaintenanceDate() == null
                ? "-"
                : DATE_FORMATTER.format(asset.getLastMaintenanceDate()));
        maintCurrentNextDateLabel.setText(asset.getNextMaintenanceDate() == null
                ? "-"
                : DATE_FORMATTER.format(asset.getNextMaintenanceDate()));

        if (maintOverrideDueDateButton != null) {
            maintOverrideDueDateButton.setVisible(scheduled);
            maintOverrideDueDateButton.setManaged(scheduled);
            maintOverrideDueDateButton.setDisable(!scheduled);
        }
        if (maintTrackingDisabledBanner != null) {
            maintTrackingDisabledBanner.setVisible(!scheduled);
            maintTrackingDisabledBanner.setManaged(!scheduled);
        }
        if (maintCompletionFormContainer != null) {
            maintCompletionFormContainer.setDisable(!scheduled);
        }

        maintDatePicker.setValue(today);
        maintNextDatePicker.setValue(null);
        maintNotesArea.clear();
        loadMaintenanceHistory(asset.getEquipmentId());
    }

    private void loadMaintenanceHistory(long equipmentId) {
        try {
            maintenanceHistory.setAll(equipmentService.findMaintenanceHistory(equipmentId));
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE,
                    "Unable to load maintenance history for equipment " + equipmentId + ".", e);
            maintenanceHistory.clear();
            String message = "Unable to load maintenance history: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Maintenance History Error", message);
        }
    }

    @FXML
    private void handleMarkUnderMaintenance() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showFormValidation("Select an active scheduled equipment asset from the table first.");
            return;
        }

        Equipment target = selectedEquipment;
        boolean confirmed = AlertUtil.showConfirmation(
                resolveWindow(),
                "Mark Under Maintenance",
                "Mark " + target.getName() + " (#" + target.getEquipmentId() + ") as Under Maintenance?",
                "This updates the machine's operational status to Under Maintenance until a maintenance completion record is logged.");
        if (!confirmed) {
            return;
        }

        long equipmentId = target.getEquipmentId();
        try {
            int updatedRows = equipmentService.markUnderMaintenance(equipmentId);
            if (updatedRows == 0) {
                String message = "Unable to mark equipment under maintenance: asset is retired, unscheduled, or no longer exists.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Maintenance Status Error", message);
                return;
            }

            Equipment refreshedUi = reloadAndSyncAsset(equipmentId, assetDetailsTab);
            if (refreshedUi != null) {
                showBanner("Marked equipment asset #" + refreshedUi.getEquipmentId()
                        + " (" + refreshedUi.getName() + ") as Under Maintenance.",
                        "banner-success");
            }
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to mark equipment under maintenance.", e);
            String message = "Unable to mark equipment under maintenance: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Maintenance Status Error", message);
        }
    }

    @FXML
    private void handleOverrideNextMaintenanceDate() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showFormValidation("Select an active scheduled equipment asset from the table first.");
            return;
        }
        if (!selectedEquipment.isMaintenanceRequired()) {
            String message = "Save routine maintenance tracking first before overriding the due date.";
            showFormValidation(message);
            AlertUtil.showError(resolveWindow(), "Schedule Override Error", message);
            return;
        }

        LocalDate chosenDate = formNextMaintenancePicker.getValue();
        if (!validateDueDateOverride(chosenDate, selectedEquipment)) {
            return;
        }

        executeOverrideNextMaintenanceDate(chosenDate, assetDetailsTab);
    }

    @FXML
    private void handleOpenOverrideDueDateDialog() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showMaintenanceValidation("Select an active scheduled equipment asset first.");
            return;
        }
        if (!selectedEquipment.isMaintenanceRequired()) {
            String message = "Routine maintenance tracking is disabled for this asset.";
            showMaintenanceValidation(message);
            AlertUtil.showError(resolveWindow(), "Schedule Override Error", message);
            return;
        }

        Equipment target = selectedEquipment;
        Dialog<LocalDate> dialog = new Dialog<>();
        dialog.setTitle("Override Next Maintenance Due Date");
        dialog.setHeaderText("Adjust scheduled due date for "
                + target.getName() + " (#" + target.getEquipmentId() + ")");
        dialog.initModality(Modality.APPLICATION_MODAL);
        Window owner = resolveWindow();
        if (owner != null) {
            dialog.initOwner(owner);
        }

        DialogPane dialogPane = dialog.getDialogPane();
        URL cssUrl = getClass().getResource(APP_STYLESHEET);
        if (cssUrl != null) {
            dialogPane.getStylesheets().add(cssUrl.toExternalForm());
        }
        dialogPane.setMinWidth(420.0);

        ButtonType applyButtonType = new ButtonType("Save Due Date", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(applyButtonType, ButtonType.CANCEL);

        DatePicker dialogDatePicker = new DatePicker(
                target.getNextMaintenanceDate() != null
                        ? target.getNextMaintenanceDate()
                        : LocalDate.now().plusMonths(
                                target.getMaintenanceIntervalMonths() != null
                                        ? target.getMaintenanceIntervalMonths()
                                        : 3));
        dialogDatePicker.setMaxWidth(Double.MAX_VALUE);

        Label metaLabel = new Label("Registered on: " + DATE_FORMATTER.format(target.getRegisteredOn())
                + (target.getLastMaintenanceDate() != null
                        ? "  |  Last serviced: " + DATE_FORMATTER.format(target.getLastMaintenanceDate())
                        : ""));
        metaLabel.getStyleClass().add("card-subtitle");
        metaLabel.setWrapText(true);

        Label inlineError = new Label();
        inlineError.getStyleClass().add("validation-message");
        inlineError.setWrapText(true);
        inlineError.setManaged(false);
        inlineError.setVisible(false);

        Button applyButton = (Button) dialogPane.lookupButton(applyButtonType);
        applyButton.getStyleClass().add("action-primary-button");

        Runnable validateDialog = () -> {
            LocalDate candidate = dialogDatePicker.getValue();
            String error = getDueDateOverrideValidationError(candidate, target);
            if (error != null) {
                inlineError.setText(error);
                inlineError.setManaged(true);
                inlineError.setVisible(true);
                applyButton.setDisable(true);
            } else {
                inlineError.setText("");
                inlineError.setManaged(false);
                inlineError.setVisible(false);
                applyButton.setDisable(false);
            }
        };

        dialogDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> validateDialog.run());
        validateDialog.run();

        VBox content = new VBox(10.0,
                new Label("NEXT SCHEDULED DUE DATE *"),
                dialogDatePicker,
                metaLabel,
                inlineError);
        content.setPadding(new Insets(12.0, 4.0, 4.0, 4.0));
        dialogPane.setContent(content);

        dialog.setResultConverter(buttonType -> buttonType == applyButtonType ? dialogDatePicker.getValue() : null);

        Optional<LocalDate> result = dialog.showAndWait();
        result.ifPresent(chosenDate -> executeOverrideNextMaintenanceDate(chosenDate, maintenanceLogTab));
    }

    private void executeOverrideNextMaintenanceDate(LocalDate newDueDate, Tab tabToSelect) {
        long equipmentId = selectedEquipment.getEquipmentId();
        try {
            int updatedRows = equipmentService.overrideNextMaintenanceDate(equipmentId, newDueDate);
            if (updatedRows == 0) {
                String message = "Unable to override next maintenance date: asset is retired, unscheduled, or no longer exists.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Schedule Override Error", message);
                return;
            }

            Equipment refreshedUi = reloadAndSyncAsset(equipmentId, tabToSelect);
            if (refreshedUi != null) {
                showBanner("Updated next maintenance due date for asset #"
                        + refreshedUi.getEquipmentId() + " (" + refreshedUi.getName() + ") to "
                        + DATE_FORMATTER.format(refreshedUi.getNextMaintenanceDate()) + ".",
                        "banner-success");
            }
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to override next maintenance date.", e);
            String message = "Unable to override next maintenance date: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Schedule Override Error", message);
        }
    }

    private boolean validateDueDateOverride(LocalDate candidateDate, Equipment asset) {
        String error = getDueDateOverrideValidationError(candidateDate, asset);
        if (error != null) {
            markFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel, error);
            showFormValidation(error);
            formNextMaintenancePicker.requestFocus();
            AlertUtil.showError(resolveWindow(), "Invalid Due Date", error);
            return false;
        }
        return true;
    }

    private String getDueDateOverrideValidationError(LocalDate candidateDate, Equipment asset) {
        if (candidateDate == null) {
            return "Select a valid next maintenance due date.";
        }
        if (candidateDate.isBefore(asset.getRegisteredOn())) {
            return "Next maintenance date cannot precede registration date ("
                    + DATE_FORMATTER.format(asset.getRegisteredOn()) + ").";
        }
        if (asset.getLastMaintenanceDate() != null
                && candidateDate.isBefore(asset.getLastMaintenanceDate())) {
            return "Next maintenance date cannot precede the previous maintenance record ("
                    + DATE_FORMATTER.format(asset.getLastMaintenanceDate()) + ").";
        }
        return null;
    }

    private Equipment reloadAndSyncAsset(long equipmentId, Tab tabToSelect) throws SQLException {
        com.gym.app.domain.Equipment refreshedDomain = equipmentService.findEquipmentById(equipmentId)
                .orElseThrow(() -> new IllegalStateException("Equipment asset could not be reloaded."));
        Equipment refreshedUi = DatabaseModelMapper.toUi(refreshedDomain);

        int index = masterEquipmentList.indexOf(selectedEquipment);
        if (index >= 0) {
            masterEquipmentList.set(index, refreshedUi);
        }
        equipmentTable.refresh();
        applyFilters();

        if (filteredEquipmentList.contains(refreshedUi)) {
            equipmentTable.getSelectionModel().select(refreshedUi);
            equipmentTable.scrollTo(refreshedUi);
            enterEditMode(refreshedUi);
            if (tabToSelect != null) {
                assetDetailTabPane.getSelectionModel().select(tabToSelect);
            }
            return refreshedUi;
        }

        equipmentTable.getSelectionModel().clearSelection();
        enterEmptyState();
        showBanner("Updated asset #" + refreshedUi.getEquipmentId() + " (" + refreshedUi.getName()
                + "); asset is now hidden by the active search/status filter.", "banner-info");
        return null;
    }

    @FXML
    private void handleSuggestThreeMonthsMaintenance() {
        LocalDate baseDate = maintDatePicker.getValue() != null ? maintDatePicker.getValue() : LocalDate.now();
        int interval = (selectedEquipment != null && selectedEquipment.getMaintenanceIntervalMonths() != null)
                ? selectedEquipment.getMaintenanceIntervalMonths()
                : 3;
        maintNextDatePicker.setValue(baseDate.plusMonths(interval));
    }

    // Clear next scheduled maintenance date override
    @FXML
    private void handleClearMaintNextDate() {
        maintNextDatePicker.setValue(null);
    }

    // Reset maintenance form inputs without mutating the asset
    @FXML
    private void handleClearMaintenanceForm() {
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();
        LocalDate today = LocalDate.now();
        maintDatePicker.setValue(today);
        maintNextDatePicker.setValue(null);
        maintNotesArea.clear();
        maintNotesArea.requestFocus();
    }

    // Record maintenance completion in database via
    // EquipmentService.completeMaintenance(...)
    @FXML
    private void handleLogMaintenance() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showMaintenanceValidation("Select an equipment asset from the inventory table first.");
            return;
        }
        if (!selectedEquipment.isMaintenanceRequired()) {
            showMaintenanceValidation("Routine maintenance is disabled for this asset.");
            return;
        }
        if (!validateMaintenanceInputs()) {
            return;
        }

        LocalDate maintDate = maintDatePicker.getValue();
        LocalDate nextMaintDateOverride = maintNextDatePicker.getValue();
        String maintNotes = safeText(maintNotesArea.getText());
        long equipmentId = selectedEquipment.getEquipmentId();

        try {
            EquipmentMaintenanceRecord record = equipmentService.completeMaintenance(
                    equipmentId,
                    maintDate,
                    maintNotes,
                    nextMaintDateOverride);

            com.gym.app.domain.Equipment refreshedDomain = equipmentService.findEquipmentById(equipmentId)
                    .orElseThrow(() -> new IllegalStateException("Maintained equipment could not be reloaded."));
            Equipment refreshedUi = DatabaseModelMapper.toUi(refreshedDomain);

            int index = masterEquipmentList.indexOf(selectedEquipment);
            if (index >= 0) {
                masterEquipmentList.set(index, refreshedUi);
            }
            equipmentTable.refresh();
            applyFilters();

            String nextScheduleOutcome = refreshedUi.getNextMaintenanceDate() != null
                    ? "; next maintenance scheduled for " + DATE_FORMATTER.format(refreshedUi.getNextMaintenanceDate())
                    : "";

            if (filteredEquipmentList.contains(refreshedUi)) {
                equipmentTable.getSelectionModel().select(refreshedUi);
                equipmentTable.scrollTo(refreshedUi);
                enterEditMode(refreshedUi);
                assetDetailTabPane.getSelectionModel().select(maintenanceLogTab);
                showBanner("Logged maintenance record #" + record.maintenanceRecordId()
                        + " for asset #" + refreshedUi.getEquipmentId()
                        + " (" + refreshedUi.getName() + ") and reset status to Operating"
                        + nextScheduleOutcome + ".",
                        "banner-success");
            } else {
                equipmentTable.getSelectionModel().clearSelection();
                enterEmptyState();
                showBanner("Logged maintenance for asset #" + refreshedUi.getEquipmentId()
                        + " (" + refreshedUi.getName() + "); asset is now hidden by the active filter.",
                        "banner-info");
            }
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to log maintenance record.", e);
            String message = "Unable to log maintenance: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Maintenance Logging Error", message);
        }
    }

    // Strict inline validation for Log / Schedule Maintenance inputs
    private boolean validateMaintenanceInputs() {
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();

        Control firstInvalid = null;
        int errorCount = 0;
        LocalDate today = LocalDate.now();
        LocalDate registeredOn = selectedEquipment != null ? selectedEquipment.getRegisteredOn() : null;
        LocalDate lastMaint = selectedEquipment != null ? selectedEquipment.getLastMaintenanceDate() : null;

        LocalDate maintDate = maintDatePicker.getValue();
        if (maintDate == null) {
            markFieldError(maintDatePicker, maintDateErrorLabel, "Maintenance date is required.");
            firstInvalid = maintDatePicker;
            errorCount++;
        } else if (maintDate.isAfter(today)) {
            markFieldError(maintDatePicker, maintDateErrorLabel, "Maintenance date cannot be in the future.");
            firstInvalid = maintDatePicker;
            errorCount++;
        } else if (registeredOn != null && maintDate.isBefore(registeredOn)) {
            markFieldError(maintDatePicker, maintDateErrorLabel,
                    "Maintenance date cannot precede registration date ("
                            + DATE_FORMATTER.format(registeredOn) + ").");
            firstInvalid = maintDatePicker;
            errorCount++;
        } else if (lastMaint != null && maintDate.isBefore(lastMaint)) {
            markFieldError(maintDatePicker, maintDateErrorLabel,
                    "Maintenance date cannot precede the previous maintenance record ("
                            + DATE_FORMATTER.format(lastMaint) + ").");
            firstInvalid = maintDatePicker;
            errorCount++;
        }

        LocalDate nextMaintDate = maintNextDatePicker.getValue();
        if (nextMaintDate != null && maintDate != null && nextMaintDate.isBefore(maintDate)) {
            markFieldError(maintNextDatePicker, maintNextDateErrorLabel,
                    "Next maintenance date cannot be earlier than maintenance date.");
            if (firstInvalid == null) {
                firstInvalid = maintNextDatePicker;
            }
            errorCount++;
        }

        String notes = safeText(maintNotesArea.getText());
        if (notes.isEmpty()) {
            markFieldError(maintNotesArea, maintNotesErrorLabel,
                    "Enter maintenance notes describing the service or inspection.");
            if (firstInvalid == null) {
                firstInvalid = maintNotesArea;
            }
            errorCount++;
        }

        if (errorCount > 0) {
            showMaintenanceValidation("Please fix the highlighted "
                    + (errorCount == 1 ? "field" : errorCount + " fields") + " before logging maintenance.");
            if (firstInvalid != null) {
                firstInvalid.requestFocus();
            }
            return false;
        }

        return true;
    }

    // Handles both Add Asset and Edit Asset via EquipmentService
    @FXML
    private void handleSaveEquipment() {
        if (currentMode == FormMode.NONE) {
            showFormValidation("Click '+ New Asset' to add an asset or select an existing row to edit.");
            return;
        }
        if (currentMode == FormMode.EDIT && selectedEquipment == null) {
            showFormValidation("Select an equipment asset from the table first.");
            return;
        }

        if (!validateFormInputs()) {
            return;
        }

        String name = safeText(formNameField.getText());
        String category = formCategoryComboBox.getValue();
        String locationZone = safeText(formLocationField.getText());
        LocalDate purchaseDate = formPurchaseDatePicker.getValue();
        String notes = safeText(formNotesArea.getText());
        boolean maintenanceRequired = maintenanceRequiredCheckBox.isSelected();
        Integer intervalMonths = maintenanceRequired
                ? parseValidIntervalMonths(formMaintenanceIntervalField.getText())
                : null;

        if (currentMode == FormMode.CREATE) {
            try {
                EquipmentDraft draft = DatabaseModelMapper.toEquipmentDraft(
                        name,
                        category,
                        locationZone,
                        purchaseDate,
                        notes,
                        maintenanceRequired,
                        intervalMonths);

                com.gym.app.domain.Equipment createdDomain = equipmentService.createEquipment(draft);
                Equipment created = DatabaseModelMapper.toUi(createdDomain);

                masterEquipmentList.add(created);
                applyFilters();

                if (filteredEquipmentList.contains(created)) {
                    equipmentTable.getSelectionModel().select(created);
                    equipmentTable.scrollTo(created);
                    showBanner("Added equipment asset #" + created.getEquipmentId()
                            + " (" + created.getName() + ").", "banner-success");
                } else {
                    enterEmptyState();
                    showBanner("Added asset #" + created.getEquipmentId() + " (" + created.getName()
                            + "), currently hidden by the active search/status filter.", "banner-info");
                }
            } catch (SQLException | RuntimeException e) {
                LOGGER.log(Level.SEVERE, "Failed to create equipment asset.", e);
                String message = "Unable to create equipment asset: " + e.getMessage();
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Create Equipment Error", message);
            }
            return;
        }

        // Update existing asset in database
        try {
            LocalDate nextMaintenanceDate = maintenanceRequired
                    ? formNextMaintenancePicker.getValue()
                    : null;
            String status = maintenanceRequired
                    ? formStatusComboBox.getValue()
                    : STATUS_OPERATING;

            Equipment candidateUi = new Equipment(
                    selectedEquipment.getEquipmentId(),
                    name,
                    category,
                    locationZone,
                    selectedEquipment.getRegisteredOn(),
                    purchaseDate,
                    notes,
                    maintenanceRequired,
                    intervalMonths,
                    nextMaintenanceDate,
                    selectedEquipment.getLastMaintenanceDate(),
                    status,
                    false);

            com.gym.app.domain.Equipment domainPayload = DatabaseModelMapper.toDomain(candidateUi);
            int affectedRows = equipmentService.updateEquipment(domainPayload);
            if (affectedRows == 0) {
                String message = "Unable to update equipment: asset no longer exists or is retired.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Update Equipment Error", message);
                return;
            }

            Equipment refreshedUi = DatabaseModelMapper.toUi(
                    domainPayload.withStatusOn(LocalDate.now()));
            int index = masterEquipmentList.indexOf(selectedEquipment);
            if (index >= 0) {
                masterEquipmentList.set(index, refreshedUi);
            }
            equipmentTable.refresh();
            applyFilters();

            if (filteredEquipmentList.contains(refreshedUi)) {
                equipmentTable.getSelectionModel().select(refreshedUi);
                enterEditMode(refreshedUi);
                showBanner("Updated equipment asset #" + refreshedUi.getEquipmentId()
                        + " (" + refreshedUi.getName() + ").", "banner-success");
            } else {
                equipmentTable.getSelectionModel().clearSelection();
                enterEmptyState();
                showBanner("Updated asset #" + refreshedUi.getEquipmentId() + " (" + refreshedUi.getName()
                        + "); asset is now hidden by the active search/status filter.", "banner-info");
            }
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to update equipment asset.", e);
            String message = "Unable to update equipment asset: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Update Equipment Error", message);
        }
    }

    // Handles Retire Asset via equipmentService.retireEquipment(id) gated behind
    // confirmation
    @FXML
    private void handleRetireEquipment() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showFormValidation("Select an equipment asset from the table before retiring.");
            return;
        }

        Equipment target = selectedEquipment;
        boolean confirmed = AlertUtil.showConfirmation(
                resolveWindow(),
                "Retire Equipment Asset",
                "Retire " + target.getName() + " (#" + target.getEquipmentId() + ")?",
                "This marks the equipment as retired and removes it from active gym inventory. "
                        + (target.isMaintenanceRequired()
                                ? "If it needs repair, set Status to 'Under Maintenance' and click Save Changes instead."
                                : "Broken equipment without a maintenance schedule should be retired."));

        if (!confirmed) {
            return;
        }

        try {
            int affectedRows = equipmentService.retireEquipment(target.getEquipmentId());
            if (affectedRows == 0) {
                String message = "Unable to retire equipment: asset no longer exists or is already retired.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Retire Equipment Error", message);
                return;
            }

            String removedSummary = "#" + target.getEquipmentId() + " (" + target.getName() + ")";
            masterEquipmentList.remove(target);
            equipmentTable.getSelectionModel().clearSelection();
            enterEmptyState();
            applyFilters();

            showBanner("Retired equipment asset " + removedSummary + ".", "banner-info");
        } catch (SQLException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Failed to retire equipment asset.", e);
            String message = "Unable to retire equipment asset: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Retire Equipment Error", message);
        }
    }

    /**
     * Validates all form fields prior to Create/Update, applying inline red borders
     * (.input-field-error) and field-level messages.
     */
    private boolean validateFormInputs() {
        clearAllFieldErrors();
        hideFormValidation();

        Control firstInvalidControl = null;
        int errorCount = 0;

        String name = safeText(formNameField.getText());
        if (name.isEmpty()) {
            markFieldError(formNameField, nameErrorLabel, "Equipment name is required.");
            firstInvalidControl = formNameField;
            errorCount++;
        } else if (name.length() > MAX_NAME_LENGTH) {
            markFieldError(formNameField, nameErrorLabel,
                    "Equipment name must be at most " + MAX_NAME_LENGTH + " characters.");
            firstInvalidControl = formNameField;
            errorCount++;
        } else if (!name.matches(".*[\\p{L}].*")) {
            markFieldError(formNameField, nameErrorLabel, "Equipment name must contain letters.");
            firstInvalidControl = formNameField;
            errorCount++;
        }

        String category = formCategoryComboBox.getValue();
        if (category == null || category.isBlank()) {
            markFieldError(formCategoryComboBox, categoryErrorLabel, "Select an equipment category.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formCategoryComboBox;
            }
            errorCount++;
        } else if (category.trim().length() > MAX_CATEGORY_LENGTH) {
            markFieldError(formCategoryComboBox, categoryErrorLabel,
                    "Category must be at most " + MAX_CATEGORY_LENGTH + " characters.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formCategoryComboBox;
            }
            errorCount++;
        }

        String status = formStatusComboBox.getValue();
        if (status == null || status.isBlank()) {
            markFieldError(formStatusComboBox, statusErrorLabel, "Select an operational status.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formStatusComboBox;
            }
            errorCount++;
        }

        String locationZone = safeText(formLocationField.getText());
        if (locationZone.isEmpty()) {
            markFieldError(formLocationField, locationErrorLabel, "Location / Zone is required.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formLocationField;
            }
            errorCount++;
        } else if (locationZone.length() > MAX_LOCATION_LENGTH) {
            markFieldError(formLocationField, locationErrorLabel,
                    "Location must be at most " + MAX_LOCATION_LENGTH + " characters.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formLocationField;
            }
            errorCount++;
        }

        LocalDate today = LocalDate.now();
        LocalDate registeredOn = getActiveRegisteredOn();

        // Purchase Date is optional; if provided, it cannot be in the future
        LocalDate purchaseDate = formPurchaseDatePicker.getValue();
        if (purchaseDate != null && purchaseDate.isAfter(today)) {
            markFieldError(formPurchaseDatePicker, purchaseDateErrorLabel,
                    "Purchase date cannot be in the future.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPurchaseDatePicker;
            }
            errorCount++;
        }

        if (maintenanceRequiredCheckBox.isSelected()) {
            Integer interval = parseValidIntervalMonths(formMaintenanceIntervalField.getText());
            if (interval == null) {
                markFieldError(formMaintenanceIntervalField, maintenanceIntervalErrorLabel,
                        "Enter a valid interval between " + MIN_INTERVAL_MONTHS
                                + " and " + MAX_INTERVAL_MONTHS + " months.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formMaintenanceIntervalField;
                }
                errorCount++;
            }

            LocalDate nextMaintenance = formNextMaintenancePicker.getValue();
            if (nextMaintenance == null) {
                markFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel,
                        "Next maintenance date is required when routine maintenance is enabled.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formNextMaintenancePicker;
                }
                errorCount++;
            } else if (nextMaintenance.isBefore(registeredOn)) {
                markFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel,
                        "Next maintenance date cannot precede registration date ("
                                + DATE_FORMATTER.format(registeredOn) + ").");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formNextMaintenancePicker;
                }
                errorCount++;
            }
        }

        if (errorCount > 0) {
            showFormValidation("Please fix the highlighted "
                    + (errorCount == 1 ? "field" : errorCount + " fields") + " before saving.");
            if (firstInvalidControl != null) {
                firstInvalidControl.requestFocus();
            }
            return false;
        }

        return true;
    }

    private LocalDate getActiveRegisteredOn() {
        if (currentMode == FormMode.EDIT && selectedEquipment != null) {
            return selectedEquipment.getRegisteredOn();
        }
        return LocalDate.now();
    }

    private Integer parseValidIntervalMonths(String rawText) {
        String text = safeText(rawText);
        if (text.isEmpty()) {
            return null;
        }
        try {
            int value = Integer.parseInt(text);
            return (value >= MIN_INTERVAL_MONTHS && value <= MAX_INTERVAL_MONTHS) ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void applyStatusBadgeStyle(Label badge, String status) {
        String normalized = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "operating" -> badge.getStyleClass().setAll("badge-active");
            case "under maintenance" -> badge.getStyleClass().setAll("badge-inactive");
            default -> badge.getStyleClass().setAll("badge-neutral");
        }
    }

    private void markFieldError(Control control, Label inlineErrorLabel, String message) {
        if (!control.getStyleClass().contains(ERROR_STYLE_CLASS)) {
            control.getStyleClass().add(ERROR_STYLE_CLASS);
        }
        inlineErrorLabel.setText(message);
        inlineErrorLabel.setManaged(true);
        inlineErrorLabel.setVisible(true);
    }

    private void clearFieldError(Control control, Label inlineErrorLabel) {
        control.getStyleClass().remove(ERROR_STYLE_CLASS);
        inlineErrorLabel.setText("");
        inlineErrorLabel.setManaged(false);
        inlineErrorLabel.setVisible(false);
    }

    private void clearAllFieldErrors() {
        clearFieldError(formNameField, nameErrorLabel);
        clearFieldError(formCategoryComboBox, categoryErrorLabel);
        clearFieldError(formStatusComboBox, statusErrorLabel);
        clearFieldError(formLocationField, locationErrorLabel);
        clearFieldError(formPurchaseDatePicker, purchaseDateErrorLabel);
        clearFieldError(formMaintenanceIntervalField, maintenanceIntervalErrorLabel);
        clearFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel);
    }

    private void clearAllMaintenanceErrors() {
        clearFieldError(maintDatePicker, maintDateErrorLabel);
        clearFieldError(maintNextDatePicker, maintNextDateErrorLabel);
        clearFieldError(maintNotesArea, maintNotesErrorLabel);
    }

    private void updateEquipmentCount() {
        int shown = filteredEquipmentList == null ? 0 : filteredEquipmentList.size();
        int total = masterEquipmentList == null ? 0 : masterEquipmentList.size();
        equipmentCountLabel.setText("Showing " + shown + " of " + total + " assets");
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

    private void showScheduleWarningBanner(String message, String styleClass) {
        scheduleWarningBanner.setText(message);
        scheduleWarningBanner.getStyleClass().setAll(styleClass);
        scheduleWarningBanner.setManaged(true);
        scheduleWarningBanner.setVisible(true);
    }

    private void hideScheduleWarningBanner() {
        scheduleWarningBanner.setText("");
        scheduleWarningBanner.setManaged(false);
        scheduleWarningBanner.setVisible(false);
    }

    private void showFormValidation(String message) {
        formValidationLabel.setText(message);
        formValidationLabel.setManaged(true);
        formValidationLabel.setVisible(true);
    }

    private void hideFormValidation() {
        formValidationLabel.setText("");
        formValidationLabel.setManaged(false);
        formValidationLabel.setVisible(false);
    }

    private void showMaintenanceValidation(String message) {
        maintValidationLabel.setText(message);
        maintValidationLabel.setManaged(true);
        maintValidationLabel.setVisible(true);
    }

    private void hideMaintenanceValidation() {
        maintValidationLabel.setText("");
        maintValidationLabel.setManaged(false);
        maintValidationLabel.setVisible(false);
    }

    private Window resolveWindow() {
        return equipmentTable != null && equipmentTable.getScene() != null
                ? equipmentTable.getScene().getWindow()
                : null;
    }

    private boolean containsIgnoreCase(String value, String normalizedQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
