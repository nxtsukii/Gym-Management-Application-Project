package com.gym.app.controllers;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.UnaryOperator;

import com.gym.app.models.Equipment;
import com.gym.app.services.StubEquipmentService;
import com.gym.app.utils.AlertUtil;

import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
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
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class EquipmentController {

    private static final String STATUS_ALL = "All";
    private static final String STATUS_OPERATIONAL = "Operational";
    private static final String STATUS_NEEDS_MAINTENANCE = "Needs Maintenance";
    private static final String STATUS_OUT_OF_SERVICE = "Out of Service";

    private static final String ERROR_STYLE_CLASS = "input-field-error";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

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
    private TableColumn<Equipment, String> idColumn;

    @FXML
    private TableColumn<Equipment, String> nameColumn;

    @FXML
    private TableColumn<Equipment, String> categoryColumn;

    @FXML
    private TableColumn<Equipment, String> brandModelColumn;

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
    private TextField formBrandModelField;

    @FXML
    private Label brandModelErrorLabel;

    @FXML
    private TextField formSerialNumberField;

    @FXML
    private Label serialNumberErrorLabel;

    @FXML
    private TextField formLocationField;

    @FXML
    private Label locationErrorLabel;

    @FXML
    private DatePicker formPurchaseDatePicker;

    @FXML
    private Label purchaseDateErrorLabel;

    @FXML
    private DatePicker formLastMaintenancePicker;

    @FXML
    private Label lastMaintenanceErrorLabel;

    @FXML
    private DatePicker formNextMaintenancePicker;

    @FXML
    private Label nextMaintenanceErrorLabel;

    @FXML
    private TextArea formNotesArea;

    @FXML
    private Label formValidationLabel;

    @FXML
    private Button clearFormButton;

    @FXML
    private Button saveButton;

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

    @FXML
    private DatePicker maintDatePicker;

    @FXML
    private Label maintDateErrorLabel;

    @FXML
    private DatePicker maintNextDatePicker;

    @FXML
    private Label maintNextDateErrorLabel;

    @FXML
    private CheckBox resetToOperationalCheckBox;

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

    private final StubEquipmentService equipmentService = new StubEquipmentService();
    private ObservableList<Equipment> masterEquipmentList;
    private FilteredList<Equipment> filteredEquipmentList;

    private FormMode currentMode = FormMode.NONE;
    private Equipment selectedEquipment;

    @FXML
    public void initialize() {
        configureFilterControls();
        configureFormControls();
        setupTableColumns();
        bindTablePipeline();
        bindSelectionListener();
        bindInstantFilterListeners();
        bindValidationClearListeners();
        enterEmptyState();
    }

    private void configureFilterControls() {
        statusFilterComboBox.getItems().setAll(
                STATUS_ALL,
                STATUS_OPERATIONAL,
                STATUS_NEEDS_MAINTENANCE,
                STATUS_OUT_OF_SERVICE);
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
                STATUS_OPERATIONAL,
                STATUS_NEEDS_MAINTENANCE,
                STATUS_OUT_OF_SERVICE);

        // Restrict serial numbers to safe alphanumeric/hyphen/slash characters
        UnaryOperator<TextFormatter.Change> serialFilter = change -> change.getControlNewText()
                .matches("[A-Za-z0-9\\-_/]*") ? change : null;
        formSerialNumberField.setTextFormatter(new TextFormatter<>(serialFilter));
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(cellData -> cellData.getValue().equipmentIdProperty());
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        categoryColumn.setCellValueFactory(cellData -> cellData.getValue().categoryProperty());
        brandModelColumn.setCellValueFactory(cellData -> cellData.getValue().brandModelProperty());
        locationColumn.setCellValueFactory(cellData -> cellData.getValue().locationZoneProperty());
        lastServicedColumn.setCellValueFactory(cellData -> cellData.getValue().lastMaintenanceDateProperty());
        nextMaintenanceColumn.setCellValueFactory(cellData -> cellData.getValue().nextMaintenanceDateProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        // Format LocalDate cleanly while preserving chronological sorting
        lastServicedColumn.setCellFactory(col -> createDateCell());
        nextMaintenanceColumn.setCellFactory(col -> createDateCell());

        // Custom TableCell factory rendering color-coded semantic status pills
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

    private TableCell<Equipment, LocalDate> createDateCell() {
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
        masterEquipmentList = equipmentService.getAllEquipment();
        filteredEquipmentList = new FilteredList<>(masterEquipmentList, item -> true);

        SortedList<Equipment> sortedEquipmentList = new SortedList<>(filteredEquipmentList);
        sortedEquipmentList.comparatorProperty().bind(equipmentTable.comparatorProperty());

        equipmentTable.setItems(sortedEquipmentList);
        updateEquipmentCount();

        masterEquipmentList.addListener((ListChangeListener<Equipment>) change -> updateEquipmentCount());
    }

    // Evaluates keyword and status filters immediately as the user types or changes
    // status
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

    // Automatically clears inline field error highlights when the user edits an
    // input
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

        formBrandModelField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formBrandModelField, brandModelErrorLabel);
            hideFormValidation();
        });

        formSerialNumberField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formSerialNumberField, serialNumberErrorLabel);
            hideFormValidation();
        });

        formLocationField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formLocationField, locationErrorLabel);
            hideFormValidation();
        });

        formPurchaseDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formPurchaseDatePicker, purchaseDateErrorLabel);
            clearFieldError(formLastMaintenancePicker, lastMaintenanceErrorLabel);
            hideFormValidation();
        });

        formLastMaintenancePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formLastMaintenancePicker, lastMaintenanceErrorLabel);
            hideFormValidation();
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

        String rawQuery = searchField.getText() == null ? "" : searchField.getText().trim();
        String normalizedQuery = rawQuery.toLowerCase(Locale.ROOT);
        String selectedStatus = statusFilterComboBox.getValue() == null
                ? STATUS_ALL
                : statusFilterComboBox.getValue();

        filteredEquipmentList.setPredicate(item -> {
            if (item == null) {
                return false;
            }

            boolean matchesStatus = STATUS_ALL.equalsIgnoreCase(selectedStatus)
                    || (item.getStatus() != null
                            && item.getStatus().trim().equalsIgnoreCase(selectedStatus));

            if (!matchesStatus) {
                return false;
            }

            if (normalizedQuery.isEmpty()) {
                return true;
            }

            return containsIgnoreCase(item.getEquipmentId(), normalizedQuery)
                    || containsIgnoreCase(item.getName(), normalizedQuery)
                    || containsIgnoreCase(item.getCategory(), normalizedQuery)
                    || containsIgnoreCase(item.getBrandModel(), normalizedQuery)
                    || containsIgnoreCase(item.getSerialNumber(), normalizedQuery)
                    || containsIgnoreCase(item.getLocationZone(), normalizedQuery);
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
    private void handleClearLastMaintenanceDate() {
        formLastMaintenancePicker.setValue(null);
    }

    @FXML
    private void handleClearNextMaintenanceDate() {
        formNextMaintenancePicker.setValue(null);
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

        retireButton.setDisable(true);
        retireButton.setVisible(false);
        retireButton.setManaged(false);

        formEquipmentIdField.setText(generateNextEquipmentId());
        clearEditableInputs();
        formCategoryComboBox.setValue("Cardio");
        formStatusComboBox.setValue(STATUS_OPERATIONAL);
        formPurchaseDatePicker.setValue(LocalDate.now());
        formLastMaintenancePicker.setValue(null);
        formNextMaintenancePicker.setValue(null);

        formNameField.requestFocus();
    }

    @FXML
    private void handleClearForm() {
        clearAllFieldErrors();
        hideFormValidation();
        clearEditableInputs();

        if (currentMode == FormMode.CREATE) {
            formCategoryComboBox.setValue("Cardio");
            formStatusComboBox.setValue(STATUS_OPERATIONAL);
            formPurchaseDatePicker.setValue(LocalDate.now());
            formLastMaintenancePicker.setValue(null);
            formNextMaintenancePicker.setValue(null);
        } else {
            formCategoryComboBox.setValue(null);
            formStatusComboBox.setValue(null);
            formPurchaseDatePicker.setValue(null);
            formLastMaintenancePicker.setValue(null);
            formNextMaintenancePicker.setValue(null);
        }

        formNameField.requestFocus();
    }

    private void clearEditableInputs() {
        formNameField.clear();
        formBrandModelField.clear();
        formSerialNumberField.clear();
        formLocationField.clear();
        formNotesArea.clear();
    }

    private void enterEmptyState() {
        currentMode = FormMode.NONE;
        selectedEquipment = null;
        clearAllFieldErrors();
        hideFormValidation();
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();

        emptyFormBox.setManaged(true);
        emptyFormBox.setVisible(true);
        assetDetailTabPane.setManaged(false);
        assetDetailTabPane.setVisible(false);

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

        emptyFormBox.setManaged(false);
        emptyFormBox.setVisible(false);
        assetDetailTabPane.setManaged(true);
        assetDetailTabPane.setVisible(true);
        maintenanceLogTab.setDisable(false);

        formModeBadge.setText("EDITING");
        formModeBadge.getStyleClass().setAll("role-chip-staff");
        saveButton.setText("Save Changes");

        retireButton.setDisable(false);
        retireButton.setVisible(true);
        retireButton.setManaged(true);

        formEquipmentIdField.setText(safeText(asset.getEquipmentId()));
        formNameField.setText(safeText(asset.getName()));
        formCategoryComboBox.setValue(asset.getCategory());
        formStatusComboBox.setValue(asset.getStatus());
        formBrandModelField.setText(safeText(asset.getBrandModel()));
        formSerialNumberField.setText(safeText(asset.getSerialNumber()));
        formLocationField.setText(safeText(asset.getLocationZone()));
        formPurchaseDatePicker.setValue(asset.getPurchaseDate());
        formLastMaintenancePicker.setValue(asset.getLastMaintenanceDate());
        formNextMaintenancePicker.setValue(asset.getNextMaintenanceDate());
        formNotesArea.setText(safeText(asset.getNotes()));

        populateMaintenanceTab(asset);
    }

    // Populate Log / Schedule Maintenance tab snapshot and default inputs
    private void populateMaintenanceTab(Equipment asset) {
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();

        maintAssetIdLabel.setText(safeText(asset.getEquipmentId()));
        maintAssetNameLabel.setText(safeText(asset.getName()));
        maintCurrentStatusBadge.setText(safeText(asset.getStatus()));
        applyStatusBadgeStyle(maintCurrentStatusBadge, asset.getStatus());

        maintCurrentLastDateLabel.setText(asset.getLastMaintenanceDate() == null
                ? "-"
                : DATE_FORMATTER.format(asset.getLastMaintenanceDate()));
        maintCurrentNextDateLabel.setText(asset.getNextMaintenanceDate() == null
                ? "-"
                : DATE_FORMATTER.format(asset.getNextMaintenanceDate()));

        LocalDate today = LocalDate.now();
        maintDatePicker.setValue(today);
        LocalDate existingNext = asset.getNextMaintenanceDate();
        maintNextDatePicker.setValue(existingNext != null && existingNext.isAfter(today)
                ? existingNext
                : today.plusMonths(3));
        resetToOperationalCheckBox.setSelected(true);
        maintNotesArea.clear();
    }

    @FXML
    private void handleSuggestThreeMonthsMaintenance() {
        LocalDate baseDate = maintDatePicker.getValue() != null ? maintDatePicker.getValue() : LocalDate.now();
        maintNextDatePicker.setValue(baseDate.plusMonths(3));
    }

    // Clear next scheduled maintenance date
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
        maintNextDatePicker.setValue(today.plusMonths(3));
        resetToOperationalCheckBox.setSelected(true);
        maintNotesArea.clear();
        maintNotesArea.requestFocus();
    }

    // Record maintenance date & notes, reset status to Operational, and update n
    // xtMaintenanceDate
    @FXML
    private void handleLogMaintenance() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showMaintenanceValidation("Select an equipment asset from the inventory table first.");
            return;
        }

        if (!validateMaintenanceInputs()) {
            return;
        }

        LocalDate maintDate = maintDatePicker.getValue();
        LocalDate nextMaintDate = maintNextDatePicker.getValue();
        boolean resetOperational = resetToOperationalCheckBox.isSelected();
        String maintNotes = safeText(maintNotesArea.getText());

        // Update model properties so TableView cells and status pill refresh
        // immediately
        selectedEquipment.setLastMaintenanceDate(maintDate);
        selectedEquipment.setNextMaintenanceDate(nextMaintDate);
        if (resetOperational) {
            selectedEquipment.setStatus(STATUS_OPERATIONAL);
        }

        String formattedLogEntry = "[" + DATE_FORMATTER.format(maintDate) + " Maintenance] " + maintNotes;
        String existingNotes = safeText(selectedEquipment.getNotes());
        String updatedNotes = existingNotes.isEmpty()
                ? formattedLogEntry
                : existingNotes + "\n" + formattedLogEntry;
        selectedEquipment.setNotes(updatedNotes);

        Equipment maintainedAsset = selectedEquipment;
        equipmentTable.refresh();
        applyFilters();

        String statusOutcome = resetOperational
                ? " and reset status to Operational"
                : " (status kept as " + maintainedAsset.getStatus() + ")";
        String nextScheduleOutcome = nextMaintDate != null
                ? "; next maintenance scheduled for " + DATE_FORMATTER.format(nextMaintDate)
                : "";

        if (filteredEquipmentList.contains(maintainedAsset)) {
            equipmentTable.getSelectionModel().select(maintainedAsset);
            equipmentTable.scrollTo(maintainedAsset);
            enterEditMode(maintainedAsset);
            assetDetailTabPane.getSelectionModel().select(maintenanceLogTab);
            showBanner("Logged maintenance for " + maintainedAsset.getEquipmentId()
                    + " (" + maintainedAsset.getName() + ")" + statusOutcome + nextScheduleOutcome + ".",
                    "banner-success");
        } else {
            equipmentTable.getSelectionModel().clearSelection();
            enterEmptyState();
            showBanner("Logged maintenance for " + maintainedAsset.getEquipmentId()
                    + " (" + maintainedAsset.getName() + ")" + statusOutcome
                    + "; asset is now hidden by the active status filter.", "banner-info");
        }
    }

    // Strict inline validation for Log / Schedule Maintenance inputs
    private boolean validateMaintenanceInputs() {
        clearAllMaintenanceErrors();
        hideMaintenanceValidation();

        Control firstInvalid = null;
        int errorCount = 0;
        LocalDate today = LocalDate.now();
        LocalDate purchaseDate = selectedEquipment != null ? selectedEquipment.getPurchaseDate() : null;

        LocalDate maintDate = maintDatePicker.getValue();
        if (maintDate == null) {
            markFieldError(maintDatePicker, maintDateErrorLabel, "Maintenance date is required.");
            firstInvalid = maintDatePicker;
            errorCount++;
        } else if (maintDate.isAfter(today)) {
            markFieldError(maintDatePicker, maintDateErrorLabel, "Maintenance date cannot be in the future.");
            firstInvalid = maintDatePicker;
            errorCount++;
        } else if (purchaseDate != null && maintDate.isBefore(purchaseDate)) {
            markFieldError(maintDatePicker, maintDateErrorLabel,
                    "Maintenance date cannot precede purchase date (" + DATE_FORMATTER.format(purchaseDate) + ").");
            firstInvalid = maintDatePicker;
            errorCount++;
        }

        LocalDate nextMaintDate = maintNextDatePicker.getValue();
        if (nextMaintDate != null) {
            if (maintDate != null && nextMaintDate.isBefore(maintDate)) {
                markFieldError(maintNextDatePicker, maintNextDateErrorLabel,
                        "Next maintenance date cannot be earlier than maintenance date.");
                if (firstInvalid == null) {
                    firstInvalid = maintNextDatePicker;
                }
                errorCount++;
            } else if (purchaseDate != null && nextMaintDate.isBefore(purchaseDate)) {
                markFieldError(maintNextDatePicker, maintNextDateErrorLabel,
                        "Next maintenance date cannot precede purchase date.");
                if (firstInvalid == null) {
                    firstInvalid = maintNextDatePicker;
                }
                errorCount++;
            }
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

    // Handles both Add Asset and Edit Asset after validation
    @FXML
    private void handleSaveEquipment() {
        if (currentMode == FormMode.NONE) {
            showFormValidation("Click '+ New' to add an asset or select an existing row to edit.");
            return;
        }
        if (currentMode == FormMode.EDIT && selectedEquipment == null) {
            showFormValidation("Select an equipment asset from the table first.");
            return;
        }

        if (!validateFormInputs()) {
            return;
        }

        String equipmentId = safeText(formEquipmentIdField.getText());
        String name = safeText(formNameField.getText());
        String category = formCategoryComboBox.getValue();
        String status = formStatusComboBox.getValue();
        String brandModel = safeText(formBrandModelField.getText());
        String serialNumber = safeText(formSerialNumberField.getText());
        String locationZone = safeText(formLocationField.getText());
        LocalDate purchaseDate = formPurchaseDatePicker.getValue();
        LocalDate lastMaintenanceDate = formLastMaintenancePicker.getValue();
        LocalDate nextMaintenanceDate = formNextMaintenancePicker.getValue();
        String notes = safeText(formNotesArea.getText());

        if (currentMode == FormMode.CREATE) {
            if (equipmentService.isDuplicateId(equipmentId, null)) {
                equipmentId = generateNextEquipmentId();
                formEquipmentIdField.setText(equipmentId);
            }

            Equipment created = new Equipment(
                    equipmentId,
                    name,
                    category,
                    brandModel,
                    serialNumber,
                    locationZone,
                    purchaseDate,
                    lastMaintenanceDate,
                    nextMaintenanceDate,
                    status,
                    notes);

            masterEquipmentList.add(created);
            applyFilters();

            if (filteredEquipmentList.contains(created)) {
                equipmentTable.getSelectionModel().select(created);
                equipmentTable.scrollTo(created);
                showBanner("Added equipment asset " + created.getEquipmentId()
                        + " (" + created.getName() + ").", "banner-success");
            } else {
                enterEmptyState();
                showBanner("Added " + created.getEquipmentId() + " (" + created.getName()
                        + "), currently hidden by the active search/status filter.", "banner-info");
            }
            return;
        }

        // Update existing asset
        selectedEquipment.setName(name);
        selectedEquipment.setCategory(category);
        selectedEquipment.setStatus(status);
        selectedEquipment.setBrandModel(brandModel);
        selectedEquipment.setSerialNumber(serialNumber);
        selectedEquipment.setLocationZone(locationZone);
        selectedEquipment.setPurchaseDate(purchaseDate);
        selectedEquipment.setLastMaintenanceDate(lastMaintenanceDate);
        selectedEquipment.setNextMaintenanceDate(nextMaintenanceDate);
        selectedEquipment.setNotes(notes);

        Equipment updatedAsset = selectedEquipment;
        equipmentTable.refresh();
        applyFilters();

        if (filteredEquipmentList.contains(updatedAsset)) {
            equipmentTable.getSelectionModel().select(updatedAsset);
            populateMaintenanceTab(updatedAsset);
            showBanner("Updated equipment asset " + updatedAsset.getEquipmentId()
                    + " (" + updatedAsset.getName() + ").", "banner-success");
        } else {
            equipmentTable.getSelectionModel().clearSelection();
            enterEmptyState();
            showBanner("Updated " + updatedAsset.getEquipmentId() + " (" + updatedAsset.getName()
                    + "); asset is now hidden by the active search/status filter.", "banner-info");
        }
    }

    // Handles Retire / Remove Asset gated behind AlertUtil.showConfirmation
    @FXML
    private void handleRetireEquipment() {
        if (currentMode != FormMode.EDIT || selectedEquipment == null) {
            showFormValidation("Select an equipment asset from the table before retiring or removing.");
            return;
        }

        Equipment target = selectedEquipment;
        boolean confirmed = AlertUtil.showConfirmation(
                resolveWindow(),
                "Retire / Remove Equipment Asset",
                "Retire and remove " + target.getName() + " (" + target.getEquipmentId() + ")?",
                "This permanently removes the asset from the active gym equipment inventory. "
                        + "If the machine is awaiting repair, set Status to 'Out of Service' and click Save Changes instead.");

        if (!confirmed) {
            return;
        }

        String removedSummary = target.getEquipmentId() + " (" + target.getName() + ")";
        masterEquipmentList.remove(target);
        equipmentTable.getSelectionModel().clearSelection();
        enterEmptyState();
        applyFilters();

        showBanner("Retired and removed equipment asset " + removedSummary + ".", "banner-info");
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
        }

        String status = formStatusComboBox.getValue();
        if (status == null || status.isBlank()) {
            markFieldError(formStatusComboBox, statusErrorLabel, "Select an operational status.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formStatusComboBox;
            }
            errorCount++;
        }

        String brandModel = safeText(formBrandModelField.getText());
        if (brandModel.isEmpty()) {
            markFieldError(formBrandModelField, brandModelErrorLabel, "Brand / Model is required.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formBrandModelField;
            }
            errorCount++;
        }

        String serialNumber = safeText(formSerialNumberField.getText());
        if (!serialNumber.isEmpty()
                && equipmentService.isDuplicateSerialNumber(serialNumber, selectedEquipment)) {
            markFieldError(formSerialNumberField, serialNumberErrorLabel,
                    "Another asset already uses this serial number.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formSerialNumberField;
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
        }

        LocalDate today = LocalDate.now();
        LocalDate purchaseDate = formPurchaseDatePicker.getValue();
        if (purchaseDate == null) {
            markFieldError(formPurchaseDatePicker, purchaseDateErrorLabel, "Purchase date is required.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPurchaseDatePicker;
            }
            errorCount++;
        } else if (purchaseDate.isAfter(today)) {
            markFieldError(formPurchaseDatePicker, purchaseDateErrorLabel,
                    "Purchase date cannot be in the future.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPurchaseDatePicker;
            }
            errorCount++;
        }

        LocalDate lastMaintenance = formLastMaintenancePicker.getValue();
        if (lastMaintenance != null) {
            if (lastMaintenance.isAfter(today)) {
                markFieldError(formLastMaintenancePicker, lastMaintenanceErrorLabel,
                        "Last serviced date cannot be in the future.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formLastMaintenancePicker;
                }
                errorCount++;
            } else if (purchaseDate != null && lastMaintenance.isBefore(purchaseDate)) {
                markFieldError(formLastMaintenancePicker, lastMaintenanceErrorLabel,
                        "Last serviced date cannot precede purchase date.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formLastMaintenancePicker;
                }
                errorCount++;
            }
        }

        LocalDate nextMaintenance = formNextMaintenancePicker.getValue();
        if (nextMaintenance != null) {
            if (purchaseDate != null && nextMaintenance.isBefore(purchaseDate)) {
                markFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel,
                        "Next maintenance date cannot precede purchase date.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formNextMaintenancePicker;
                }
                errorCount++;
            } else if (lastMaintenance != null && nextMaintenance.isBefore(lastMaintenance)) {
                markFieldError(formNextMaintenancePicker, nextMaintenanceErrorLabel,
                        "Next maintenance date cannot precede last serviced date.");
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

    private String generateNextEquipmentId() {
        int maxNumber = 1000;
        for (Equipment item : masterEquipmentList) {
            String id = item.getEquipmentId();
            if (id != null && id.toUpperCase(Locale.ROOT).startsWith("EQP-")) {
                try {
                    int number = Integer.parseInt(id.substring(4).trim());
                    if (number > maxNumber) {
                        maxNumber = number;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore non-numeric suffixes
                }
            }
        }
        return "EQP-" + (maxNumber + 1);
    }

    private void applyStatusBadgeStyle(Label badge, String status) {
        String normalized = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "operational" -> badge.getStyleClass().setAll("badge-active");
            case "needs maintenance" -> badge.getStyleClass().setAll("badge-inactive");
            case "out of service" -> badge.getStyleClass().setAll("badge-expired");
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
        clearFieldError(formBrandModelField, brandModelErrorLabel);
        clearFieldError(formSerialNumberField, serialNumberErrorLabel);
        clearFieldError(formLocationField, locationErrorLabel);
        clearFieldError(formPurchaseDatePicker, purchaseDateErrorLabel);
        clearFieldError(formLastMaintenancePicker, lastMaintenanceErrorLabel);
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