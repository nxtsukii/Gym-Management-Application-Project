package com.gym.app.controllers;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.domain.PersonnelDraft;
import com.gym.app.models.Personnel;
import com.gym.app.repository.JdbcPersonnelRepository;
import com.gym.app.services.PersonnelService;
import com.gym.app.utils.AlertUtil;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class PersonnelController {

    private static final String ROLE_ALL = "All";
    private static final String ROLE_STAFF = "Staff";
    private static final String ROLE_PT = "Personal Trainer";

    private static final String STATUS_ACTIVE = "Active";
    private static final String STATUS_ON_LEAVE = "On Leave";
    private static final String STATUS_INACTIVE = "Inactive";

    private static final String ID_ASSIGNED_ON_CREATE = "Assigned when saved";
    private static final String ERROR_STYLE_CLASS = "input-field-error";

    private static final int MAX_FULL_NAME_LENGTH = 100;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_EMAIL_LENGTH = 100;
    private static final int MAX_ROLE_DETAIL_LENGTH = 100;

    private enum FormMode {
        NONE,
        CREATE,
        EDIT
    }

    // Top Filter Bar
    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> roleFilterComboBox;

    @FXML
    private Label feedbackBanner;

    // Left/Center TableView
    @FXML
    private Label personnelCountLabel;

    @FXML
    private TableView<Personnel> personnelTable;

    @FXML
    private TableColumn<Personnel, String> idColumn;

    @FXML
    private TableColumn<Personnel, String> nameColumn;

    @FXML
    private TableColumn<Personnel, String> positionColumn;

    @FXML
    private TableColumn<Personnel, String> phoneColumn;

    @FXML
    private TableColumn<Personnel, String> specialtyShiftColumn;

    @FXML
    private TableColumn<Personnel, String> statusColumn;

    // Right-Side CRUD Form
    @FXML
    private Label formModeBadge;

    @FXML
    private Button newPersonnelButton;

    @FXML
    private VBox emptyFormBox;

    @FXML
    private ScrollPane formScrollPane;

    @FXML
    private TextField formPersonnelIdField;

    @FXML
    private TextField formFullNameField;

    @FXML
    private Label nameErrorLabel;

    @FXML
    private ComboBox<String> formPositionComboBox;

    @FXML
    private Label positionErrorLabel;

    @FXML
    private ComboBox<String> formStatusComboBox;

    @FXML
    private Label statusErrorLabel;

    @FXML
    private TextField formPhoneField;

    @FXML
    private Label phoneErrorLabel;

    @FXML
    private TextField formEmailField;

    @FXML
    private Label emailErrorLabel;

    @FXML
    private VBox specialtyFieldContainer;

    @FXML
    private Label specialtyFieldLabel;

    @FXML
    private TextField formSpecialtyShiftField;

    @FXML
    private Label specialtyErrorLabel;

    @FXML
    private Label formValidationLabel;

    @FXML
    private Button clearFormButton;

    @FXML
    private Button saveButton;

    @FXML
    private Button deleteButton;

    private final ListChangeListener<Personnel> personnelListListener = change -> updatePersonnelCount();

    private PersonnelService personnelService;
    private ObservableList<Personnel> masterPersonnelList = FXCollections.observableArrayList();
    private FilteredList<Personnel> filteredPersonnelList;

    private FormMode currentMode = FormMode.NONE;
    private Personnel selectedPersonnel;
    private boolean populatingForm;

    public PersonnelController() {
        this(createDatabasePersonnelService());
    }

    public PersonnelController(PersonnelService personnelService) {
        this.personnelService = Objects.requireNonNull(
                personnelService, "Personnel service must not be null.");
    }

    private static PersonnelService createDatabasePersonnelService() {
        return new PersonnelService(new JdbcPersonnelRepository(new DatabaseConnection()));
    }

    public void setSharedData(ObservableList<Personnel> sharedPersonnel, PersonnelService service) {
        if (masterPersonnelList != null) {
            masterPersonnelList.removeListener(personnelListListener);
        }
        masterPersonnelList = Objects.requireNonNull(
                sharedPersonnel, "Shared personnel data must not be null.");
        personnelService = Objects.requireNonNull(
                service, "Personnel service must not be null.");
        bindTablePipeline();
    }

    @FXML
    public void initialize() {
        configureFilterControls();
        configureFormControls();
        setupTableColumns();
        bindTablePipeline();
        bindSelectionListener();
        bindInstantFilterListeners();
        bindConditionalAndValidationListeners();
        enterEmptyState();
    }

    private void configureFilterControls() {
        roleFilterComboBox.getItems().setAll(ROLE_ALL, ROLE_STAFF, ROLE_PT);
        roleFilterComboBox.setValue(ROLE_ALL);
    }

    private void configureFormControls() {
        formPositionComboBox.getItems().setAll(ROLE_STAFF, ROLE_PT);
        formStatusComboBox.getItems().setAll(STATUS_ACTIVE, STATUS_ON_LEAVE, STATUS_INACTIVE);
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(cellData -> cellData.getValue().personnelIdProperty());
        idColumn.setComparator(createNumericIdComparator());
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().fullNameProperty());
        positionColumn.setCellValueFactory(cellData -> cellData.getValue().positionProperty());
        phoneColumn.setCellValueFactory(cellData -> cellData.getValue().phoneProperty());
        specialtyShiftColumn.setCellValueFactory(cellData -> cellData.getValue().specialtyOrShiftProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        // Render "-" cleanly when a Staff or Personal Trainer record has no
        // shift/specialty
        specialtyShiftColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(value == null || value.isBlank() ? "-" : value);
                }
            }
        });

        // Render status as semantic pill badges matching app.css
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

        personnelTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
    }

    // Wires ObservableList -> FilteredList -> SortedList and binds table comparator
    private void bindTablePipeline() {
        if (masterPersonnelList == null) {
            masterPersonnelList = FXCollections.observableArrayList();
        }
        masterPersonnelList.removeListener(personnelListListener);
        filteredPersonnelList = new FilteredList<>(masterPersonnelList, person -> true);

        SortedList<Personnel> sortedPersonnelList = new SortedList<>(filteredPersonnelList);
        sortedPersonnelList.comparatorProperty().bind(personnelTable.comparatorProperty());

        personnelTable.setItems(sortedPersonnelList);
        updatePersonnelCount();

        masterPersonnelList.addListener(personnelListListener);
    }

    // Re-evaluates active keyword & role filters immediately on user input
    private void bindInstantFilterListeners() {
        searchField.textProperty().addListener((obs, oldQuery, newQuery) -> applyFilters());
        roleFilterComboBox.valueProperty().addListener((obs, oldRole, newRole) -> applyFilters());
    }

    // Syncs TableView row selection to the right-hand Edit/Delete form
    private void bindSelectionListener() {
        personnelTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSelection, newSelection) -> {
                    if (newSelection != null) {
                        enterEditMode(newSelection);
                    } else if (currentMode == FormMode.EDIT) {
                        enterEmptyState();
                    }
                });
    }

    // Wires dynamic role-detail field toggling and auto-clearing inline error
    // states
    private void bindConditionalAndValidationListeners() {
        formPositionComboBox.valueProperty().addListener((obs, oldPos, newPos) -> {
            clearFieldError(formPositionComboBox, positionErrorLabel);
            hideFormValidation();
            if (!populatingForm
                    && oldPos != null
                    && newPos != null
                    && !oldPos.equalsIgnoreCase(newPos)) {
                formSpecialtyShiftField.clear();
            }
            updateRoleDetailField(newPos);
        });

        formStatusComboBox.valueProperty().addListener((obs, oldStatus, newStatus) -> {
            clearFieldError(formStatusComboBox, statusErrorLabel);
            hideFormValidation();
        });

        formFullNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formFullNameField, nameErrorLabel);
            hideFormValidation();
        });

        formPhoneField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formPhoneField, phoneErrorLabel);
            hideFormValidation();
        });

        formEmailField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formEmailField, emailErrorLabel);
            hideFormValidation();
        });

        formSpecialtyShiftField.textProperty().addListener((obs, oldVal, newVal) -> {
            clearFieldError(formSpecialtyShiftField, specialtyErrorLabel);
            hideFormValidation();
        });
    }

    /**
     * Toggles the role-specific detail input to match chk_personnel_role_detail:
     * - STAFF: shows optional Staff Shift (staffShift), keeping trainerSpecialty
     * null.
     * - PERSONAL_TRAINER: shows optional Trainer Specialty (trainerSpecialty),
     * keeping staffShift null.
     */
    private void updateRoleDetailField(String position) {
        String normalizedPosition = safeText(position);
        boolean isStaff = ROLE_STAFF.equalsIgnoreCase(normalizedPosition);
        boolean isPersonalTrainer = ROLE_PT.equalsIgnoreCase(normalizedPosition);
        boolean showRoleDetail = isStaff || isPersonalTrainer;

        specialtyFieldContainer.setVisible(showRoleDetail);
        specialtyFieldContainer.setManaged(showRoleDetail);
        formSpecialtyShiftField.setDisable(!showRoleDetail);
        clearFieldError(formSpecialtyShiftField, specialtyErrorLabel);

        if (isStaff) {
            if (specialtyFieldLabel != null) {
                specialtyFieldLabel.setText("STAFF SHIFT");
            }
            formSpecialtyShiftField.setPromptText("e.g. Morning (06:00 - 14:00) (Optional)");
        } else if (isPersonalTrainer) {
            if (specialtyFieldLabel != null) {
                specialtyFieldLabel.setText("TRAINER SPECIALTY");
            }
            formSpecialtyShiftField.setPromptText("e.g. Strength & Hypertrophy (Optional)");
        }
    }

    private void applyFilters() {
        if (filteredPersonnelList == null) {
            return;
        }

        String rawQuery = searchField.getText() == null ? "" : searchField.getText().trim();
        String normalizedQuery = rawQuery.toLowerCase(Locale.ROOT);
        String selectedRole = roleFilterComboBox.getValue() == null ? ROLE_ALL : roleFilterComboBox.getValue();

        filteredPersonnelList.setPredicate(person -> {
            if (person == null) {
                return false;
            }

            boolean matchesRole = ROLE_ALL.equalsIgnoreCase(selectedRole)
                    || (person.getPosition() != null
                            && person.getPosition().trim().equalsIgnoreCase(selectedRole));

            if (!matchesRole) {
                return false;
            }

            if (normalizedQuery.isEmpty()) {
                return true;
            }

            return containsIgnoreCase(person.getPersonnelId(), normalizedQuery)
                    || containsIgnoreCase(person.getFullName(), normalizedQuery)
                    || containsIgnoreCase(person.getPhone(), normalizedQuery)
                    || containsIgnoreCase(person.getEmail(), normalizedQuery)
                    || containsIgnoreCase(person.getSpecialtyOrShift(), normalizedQuery);
        });

        updatePersonnelCount();

        if (filteredPersonnelList.isEmpty() && (!normalizedQuery.isEmpty() || !ROLE_ALL.equals(selectedRole))) {
            showBanner("No personnel matched the current search or role filter.", "banner-warning");
        } else if (feedbackBanner.isVisible() && feedbackBanner.getStyleClass().contains("banner-warning")) {
            hideBanner();
        }
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        roleFilterComboBox.setValue(ROLE_ALL);
        personnelTable.getSelectionModel().clearSelection();
        enterEmptyState();
        hideBanner();
    }

    // Enters Create mode with a database-assigned ID placeholder
    @FXML
    private void handleNewPersonnel() {
        personnelTable.getSelectionModel().clearSelection();
        selectedPersonnel = null;
        currentMode = FormMode.CREATE;

        clearAllFieldErrors();
        hideFormValidation();

        emptyFormBox.setManaged(false);
        emptyFormBox.setVisible(false);
        formScrollPane.setManaged(true);
        formScrollPane.setVisible(true);

        formModeBadge.setText("NEW RECORD");
        formModeBadge.getStyleClass().setAll("badge-active");
        saveButton.setText("Create Record");

        // Hide Delete button when creating an unsaved record
        deleteButton.setDisable(true);
        deleteButton.setVisible(false);
        deleteButton.setManaged(false);

        populatingForm = true;
        try {
            formPersonnelIdField.setText(ID_ASSIGNED_ON_CREATE);
            formPersonnelIdField.setDisable(true);
            clearEditableInputs();
            formPositionComboBox.setValue(ROLE_STAFF);
            formStatusComboBox.setValue(STATUS_ACTIVE);
            updateRoleDetailField(ROLE_STAFF);
        } finally {
            populatingForm = false;
        }

        formFullNameField.requestFocus();
    }

    // Clears all editable inputs and validation states in the right-hand form
    @FXML
    private void handleClearForm() {
        clearAllFieldErrors();
        hideFormValidation();
        clearEditableInputs();

        populatingForm = true;
        try {
            if (currentMode == FormMode.CREATE) {
                formPositionComboBox.setValue(ROLE_STAFF);
                formStatusComboBox.setValue(STATUS_ACTIVE);
                updateRoleDetailField(ROLE_STAFF);
            } else {
                formPositionComboBox.setValue(null);
                formStatusComboBox.setValue(null);
                updateRoleDetailField(null);
            }
        } finally {
            populatingForm = false;
        }

        formFullNameField.requestFocus();
    }

    private void clearEditableInputs() {
        formFullNameField.clear();
        formPhoneField.clear();
        formEmailField.clear();
        formSpecialtyShiftField.clear();
    }

    private void enterEmptyState() {
        currentMode = FormMode.NONE;
        selectedPersonnel = null;
        clearAllFieldErrors();
        hideFormValidation();

        emptyFormBox.setManaged(true);
        emptyFormBox.setVisible(true);
        formScrollPane.setManaged(false);
        formScrollPane.setVisible(false);

        deleteButton.setDisable(true);
        deleteButton.setVisible(false);
        deleteButton.setManaged(false);

        formModeBadge.setText("NO SELECTION");
        formModeBadge.getStyleClass().setAll("badge-neutral");
    }

    private void enterEditMode(Personnel person) {
        currentMode = FormMode.EDIT;
        selectedPersonnel = person;
        clearAllFieldErrors();
        hideFormValidation();

        emptyFormBox.setManaged(false);
        emptyFormBox.setVisible(false);
        formScrollPane.setManaged(true);
        formScrollPane.setVisible(true);

        formModeBadge.setText("EDITING");
        formModeBadge.getStyleClass().setAll("role-chip-staff");
        saveButton.setText("Save Changes");

        deleteButton.setDisable(false);
        deleteButton.setVisible(true);
        deleteButton.setManaged(true);

        populatingForm = true;
        try {
            formPersonnelIdField.setText(safeText(person.getPersonnelId()));
            formPersonnelIdField.setDisable(false);
            formFullNameField.setText(safeText(person.getFullName()));
            formPositionComboBox.setValue(person.getPosition());
            formStatusComboBox.setValue(person.getStatus());
            formPhoneField.setText(safeText(person.getPhone()));
            formEmailField.setText(safeText(person.getEmail()));

            updateRoleDetailField(person.getPosition());
            formSpecialtyShiftField.setText(safeText(person.getSpecialtyOrShift()));
        } finally {
            populatingForm = false;
        }
    }

    // Handles both Create and Update against MySQL after strict inline validation
    @FXML
    private void handleSavePersonnel() {
        if (currentMode == FormMode.NONE) {
            showFormValidation("Click '+ New' to add a record or select an existing row to edit.");
            return;
        }
        if (currentMode == FormMode.EDIT && selectedPersonnel == null) {
            showFormValidation("Select a personnel record from the table first.");
            return;
        }

        if (!validateFormInputs()) {
            return;
        }

        String fullName = safeText(formFullNameField.getText());
        String position = formPositionComboBox.getValue();
        String status = formStatusComboBox.getValue();
        String phone = safeText(formPhoneField.getText());
        String email = safeText(formEmailField.getText());
        String roleDetail = safeText(formSpecialtyShiftField.getText());

        if (currentMode == FormMode.CREATE) {
            try {
                PersonnelDraft draft = DatabaseModelMapper.toPersonnelDraft(
                        fullName, phone, email, position, status, roleDetail);
                com.gym.app.domain.Personnel createdDomain = personnelService.createPersonnel(draft);
                Personnel created = DatabaseModelMapper.toUi(createdDomain);

                masterPersonnelList.add(created);
                applyFilters();

                if (filteredPersonnelList.contains(created)) {
                    personnelTable.getSelectionModel().select(created);
                    personnelTable.scrollTo(created);
                    showBanner("Created " + position + " record " + created.getPersonnelId()
                            + " (" + created.getFullName() + ").", "banner-success");
                } else {
                    enterEmptyState();
                    showBanner("Created " + created.getPersonnelId() + " (" + created.getFullName()
                            + "), currently hidden by the active search/role filter.", "banner-info");
                }
            } catch (SQLException | RuntimeException e) {
                String message = "Unable to create personnel record: " + e.getMessage();
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Create Personnel Error", message);
            }
            return;
        }

        // Update existing record in MySQL
        try {
            long personnelId = parsePersonnelId(selectedPersonnel.getPersonnelId());
            com.gym.app.domain.Personnel updatedDomain = DatabaseModelMapper.toDomain(
                    personnelId, fullName, phone, email, position, status, roleDetail);
            int affectedRows = personnelService.updatePersonnel(updatedDomain);
            if (affectedRows == 0) {
                String message = "Unable to update personnel record: record no longer exists in the database.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Update Personnel Error", message);
                return;
            }

            Personnel mappedUi = DatabaseModelMapper.toUi(updatedDomain);
            selectedPersonnel.setFullName(mappedUi.getFullName());
            selectedPersonnel.setPosition(mappedUi.getPosition());
            selectedPersonnel.setStatus(mappedUi.getStatus());
            selectedPersonnel.setPhone(mappedUi.getPhone());
            selectedPersonnel.setEmail(mappedUi.getEmail());
            selectedPersonnel.setSpecialtyOrShift(mappedUi.getSpecialtyOrShift());

            Personnel updatedRecord = selectedPersonnel;
            personnelTable.refresh();
            applyFilters();

            if (filteredPersonnelList.contains(updatedRecord)) {
                personnelTable.getSelectionModel().select(updatedRecord);
                showBanner("Updated personnel record " + updatedRecord.getPersonnelId()
                        + " (" + updatedRecord.getFullName() + ").", "banner-success");
            } else {
                personnelTable.getSelectionModel().clearSelection();
                enterEmptyState();
                showBanner("Updated " + updatedRecord.getPersonnelId() + " (" + updatedRecord.getFullName()
                        + "); record is now hidden by the active search/role filter.", "banner-info");
            }
        } catch (SQLException | RuntimeException e) {
            String message = "Unable to update personnel record: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Update Personnel Error", message);
        }
    }

    // Handles hard delete in MySQL gated behind AlertUtil.showConfirmation(...)
    @FXML
    private void handleDeletePersonnel() {
        if (currentMode != FormMode.EDIT || selectedPersonnel == null) {
            showFormValidation("Select a personnel record from the table before deleting.");
            return;
        }

        Personnel target = selectedPersonnel;
        boolean confirmed = AlertUtil.showConfirmation(
                resolveWindow(),
                "Delete Personnel Record",
                "Delete " + target.getFullName() + " (" + target.getPersonnelId() + ")?",
                "This permanently deletes the " + target.getPosition() + " record from the database. "
                        + "If you only wish to suspend access temporarily, change Status to 'Inactive' and click Save Changes.");

        if (!confirmed) {
            return;
        }

        try {
            long personnelId = parsePersonnelId(target.getPersonnelId());
            int deletedRows = personnelService.deletePersonnel(personnelId);
            if (deletedRows == 0) {
                String message = "Unable to delete personnel record: record no longer exists in the database.";
                showBanner(message, "banner-error");
                AlertUtil.showError(resolveWindow(), "Delete Personnel Error", message);
                return;
            }

            String deletedSummary = target.getPersonnelId() + " (" + target.getFullName() + ")";
            masterPersonnelList.remove(target);
            personnelTable.getSelectionModel().clearSelection();
            enterEmptyState();
            applyFilters();

            showBanner("Deleted personnel record " + deletedSummary + ".", "banner-info");
        } catch (SQLException | RuntimeException e) {
            String message = "Unable to delete personnel record: " + e.getMessage();
            showBanner(message, "banner-error");
            AlertUtil.showError(resolveWindow(), "Delete Personnel Error", message);
        }
    }

    /**
     * Validates all form fields prior to Create/Update, applying inline red error
     * borders (.input-field-error) and field-level error messages.
     */
    private boolean validateFormInputs() {
        clearAllFieldErrors();
        hideFormValidation();

        Control firstInvalidControl = null;
        int errorCount = 0;

        String fullName = safeText(formFullNameField.getText());
        if (fullName.isEmpty()) {
            markFieldError(formFullNameField, nameErrorLabel, "Full name is required.");
            firstInvalidControl = formFullNameField;
            errorCount++;
        } else if (fullName.length() > MAX_FULL_NAME_LENGTH) {
            markFieldError(formFullNameField, nameErrorLabel,
                    "Full name must be at most " + MAX_FULL_NAME_LENGTH + " characters.");
            firstInvalidControl = formFullNameField;
            errorCount++;
        } else if (!fullName.matches(".*[\\p{L}].*")) {
            markFieldError(formFullNameField, nameErrorLabel, "Full name must include alphabetic characters.");
            firstInvalidControl = formFullNameField;
            errorCount++;
        }

        String position = formPositionComboBox.getValue();
        if (position == null || position.isBlank()) {
            markFieldError(formPositionComboBox, positionErrorLabel, "Select a position.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPositionComboBox;
            }
            errorCount++;
        }

        String status = formStatusComboBox.getValue();
        if (status == null || status.isBlank()) {
            markFieldError(formStatusComboBox, statusErrorLabel, "Select a status.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formStatusComboBox;
            }
            errorCount++;
        }

        String phone = safeText(formPhoneField.getText());
        String digitsOnly = phone.replaceAll("\\D", "");
        if (phone.isEmpty()) {
            markFieldError(formPhoneField, phoneErrorLabel, "Phone number is required.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPhoneField;
            }
            errorCount++;
        } else if (phone.length() > MAX_PHONE_LENGTH
                || !phone.matches("[0-9+\\-\\s]+")
                || digitsOnly.length() < 8
                || digitsOnly.length() > 15) {
            markFieldError(formPhoneField, phoneErrorLabel, "Enter a valid phone number (8–15 digits).");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPhoneField;
            }
            errorCount++;
        } else if (isDuplicatePhone(digitsOnly, selectedPersonnel)) {
            markFieldError(formPhoneField, phoneErrorLabel, "Another personnel record already uses this phone.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formPhoneField;
            }
            errorCount++;
        }

        String email = safeText(formEmailField.getText());
        if (!email.isEmpty()) {
            if (email.length() > MAX_EMAIL_LENGTH) {
                markFieldError(formEmailField, emailErrorLabel,
                        "Email must be at most " + MAX_EMAIL_LENGTH + " characters.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formEmailField;
                }
                errorCount++;
            } else if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                markFieldError(formEmailField, emailErrorLabel, "Enter a valid email address or leave blank.");
                if (firstInvalidControl == null) {
                    firstInvalidControl = formEmailField;
                }
                errorCount++;
            }
        }

        // Staff Shift (STAFF) and Trainer Specialty (PERSONAL_TRAINER) are both
        // optional (nullable in schema.sql)
        String roleDetail = safeText(formSpecialtyShiftField.getText());
        if (roleDetail.length() > MAX_ROLE_DETAIL_LENGTH) {
            String fieldName = ROLE_PT.equalsIgnoreCase(safeText(position))
                    ? "Trainer specialty"
                    : "Staff shift";
            markFieldError(formSpecialtyShiftField, specialtyErrorLabel,
                    fieldName + " must be at most " + MAX_ROLE_DETAIL_LENGTH + " characters.");
            if (firstInvalidControl == null) {
                firstInvalidControl = formSpecialtyShiftField;
            }
            errorCount++;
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

    private boolean isDuplicatePhone(String candidateDigits, Personnel excludedRecord) {
        return masterPersonnelList.stream()
                .filter(existing -> existing != excludedRecord)
                .map(existing -> safeText(existing.getPhone()).replaceAll("\\D", ""))
                .anyMatch(existingDigits -> !existingDigits.isEmpty() && existingDigits.equals(candidateDigits));
    }

    private static long parsePersonnelId(String rawId) {
        String text = rawId == null ? "" : rawId.trim();
        long parsed = Long.parseLong(text);
        if (parsed <= 0) {
            throw new IllegalArgumentException("Personnel ID must be positive.");
        }
        return parsed;
    }

    private static Comparator<String> createNumericIdComparator() {
        return (left, right) -> {
            if (Objects.equals(left, right)) {
                return 0;
            }
            if (left == null) {
                return -1;
            }
            if (right == null) {
                return 1;
            }
            try {
                return Long.compare(Long.parseLong(left.trim()), Long.parseLong(right.trim()));
            } catch (NumberFormatException ignored) {
                return left.compareToIgnoreCase(right);
            }
        };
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
        clearFieldError(formFullNameField, nameErrorLabel);
        clearFieldError(formPositionComboBox, positionErrorLabel);
        clearFieldError(formStatusComboBox, statusErrorLabel);
        clearFieldError(formPhoneField, phoneErrorLabel);
        clearFieldError(formEmailField, emailErrorLabel);
        clearFieldError(formSpecialtyShiftField, specialtyErrorLabel);
    }

    private void applyStatusBadgeStyle(Label badge, String status) {
        String normalized = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "active" -> badge.getStyleClass().setAll("badge-active");
            case "on leave" -> badge.getStyleClass().setAll("badge-inactive");
            case "inactive" -> badge.getStyleClass().setAll("badge-expired");
            default -> badge.getStyleClass().setAll("badge-neutral");
        }
    }

    private void updatePersonnelCount() {
        int shown = filteredPersonnelList == null ? 0 : filteredPersonnelList.size();
        int total = masterPersonnelList == null ? 0 : masterPersonnelList.size();
        personnelCountLabel.setText("Showing " + shown + " of " + total + " personnel");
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

    private Window resolveWindow() {
        return personnelTable != null && personnelTable.getScene() != null
                ? personnelTable.getScene().getWindow()
                : null;
    }

    private boolean containsIgnoreCase(String value, String normalizedQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
