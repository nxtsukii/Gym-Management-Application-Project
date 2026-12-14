package com.gym.app.models;

import java.time.LocalDate;
import java.util.Objects;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Equipment {

    private final LongProperty equipmentId = new SimpleLongProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty category = new SimpleStringProperty();
    private final StringProperty locationZone = new SimpleStringProperty();
    private final ObjectProperty<LocalDate> registeredOn = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> purchaseDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> lastMaintenanceDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> nextMaintenanceDate = new SimpleObjectProperty<>();
    private final BooleanProperty maintenanceRequired = new SimpleBooleanProperty();
    private final ObjectProperty<Integer> maintenanceIntervalMonths = new SimpleObjectProperty<>();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty notes = new SimpleStringProperty();
    private final BooleanProperty retired = new SimpleBooleanProperty();

    public Equipment(long equipmentId,
            String name,
            String category,
            String locationZone,
            LocalDate registeredOn,
            LocalDate purchaseDate,
            String notes,
            boolean maintenanceRequired,
            Integer maintenanceIntervalMonths,
            LocalDate nextMaintenanceDate,
            LocalDate lastMaintenanceDate,
            String status,
            boolean retired) {
        setEquipmentId(equipmentId);
        setName(name);
        setCategory(category);
        setLocationZone(locationZone);
        setRegisteredOn(registeredOn);
        setPurchaseDate(purchaseDate);
        setNotes(notes);
        setMaintenanceRequired(maintenanceRequired);
        setMaintenanceIntervalMonths(maintenanceIntervalMonths);
        setNextMaintenanceDate(nextMaintenanceDate);
        setLastMaintenanceDate(lastMaintenanceDate);
        setStatus(status);
        setRetired(retired);
    }

    public long getEquipmentId() {
        return equipmentId.get();
    }

    public void setEquipmentId(long equipmentId) {
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("Equipment ID must be positive.");
        }
        this.equipmentId.set(equipmentId);
    }

    public LongProperty equipmentIdProperty() {
        return equipmentId;
    }

    public String getName() {
        return name.get();
    }

    public void setName(String name) {
        this.name.set(requireText(name, "Equipment name"));
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getCategory() {
        return category.get();
    }

    public void setCategory(String category) {
        this.category.set(requireText(category, "Category"));
    }

    public StringProperty categoryProperty() {
        return category;
    }

    public String getLocationZone() {
        return locationZone.get();
    }

    public void setLocationZone(String locationZone) {
        this.locationZone.set(requireText(locationZone, "Location / Zone"));
    }

    public StringProperty locationZoneProperty() {
        return locationZone;
    }

    public LocalDate getRegisteredOn() {
        return registeredOn.get();
    }

    public void setRegisteredOn(LocalDate registeredOn) {
        this.registeredOn.set(Objects.requireNonNull(registeredOn, "Registration date must not be null."));
    }

    public ObjectProperty<LocalDate> registeredOnProperty() {
        return registeredOn;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate.get();
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate.set(purchaseDate);
    }

    public ObjectProperty<LocalDate> purchaseDateProperty() {
        return purchaseDate;
    }

    public LocalDate getLastMaintenanceDate() {
        return lastMaintenanceDate.get();
    }

    public void setLastMaintenanceDate(LocalDate lastMaintenanceDate) {
        if (lastMaintenanceDate != null && getRegisteredOn() != null
                && lastMaintenanceDate.isBefore(getRegisteredOn())) {
            throw new IllegalArgumentException("Last maintenance date cannot precede registration date.");
        }
        this.lastMaintenanceDate.set(lastMaintenanceDate);
    }

    public ObjectProperty<LocalDate> lastMaintenanceDateProperty() {
        return lastMaintenanceDate;
    }

    public LocalDate getNextMaintenanceDate() {
        return nextMaintenanceDate.get();
    }

    public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) {
        if (nextMaintenanceDate != null) {
            if (getRegisteredOn() != null && nextMaintenanceDate.isBefore(getRegisteredOn())) {
                throw new IllegalArgumentException("Next maintenance date cannot precede registration date.");
            }
            if (getLastMaintenanceDate() != null && nextMaintenanceDate.isBefore(getLastMaintenanceDate())) {
                throw new IllegalArgumentException(
                        "Next maintenance date cannot be earlier than last maintenance date.");
            }
        }
        this.nextMaintenanceDate.set(nextMaintenanceDate);
    }

    public ObjectProperty<LocalDate> nextMaintenanceDateProperty() {
        return nextMaintenanceDate;
    }

    public boolean isMaintenanceRequired() {
        return maintenanceRequired.get();
    }

    public void setMaintenanceRequired(boolean maintenanceRequired) {
        this.maintenanceRequired.set(maintenanceRequired);
    }

    public BooleanProperty maintenanceRequiredProperty() {
        return maintenanceRequired;
    }

    public Integer getMaintenanceIntervalMonths() {
        return maintenanceIntervalMonths.get();
    }

    public void setMaintenanceIntervalMonths(Integer maintenanceIntervalMonths) {
        if (maintenanceIntervalMonths != null
                && (maintenanceIntervalMonths <= 0 || maintenanceIntervalMonths > 65_535)) {
            throw new IllegalArgumentException("Maintenance interval must be between 1 and 65535 months.");
        }
        this.maintenanceIntervalMonths.set(maintenanceIntervalMonths);
    }

    public ObjectProperty<Integer> maintenanceIntervalMonthsProperty() {
        return maintenanceIntervalMonths;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(requireText(status, "Status"));
    }

    public StringProperty statusProperty() {
        return status;
    }

    public String getNotes() {
        return notes.get();
    }

    public void setNotes(String notes) {
        this.notes.set(notes == null ? "" : notes.trim());
    }

    public StringProperty notesProperty() {
        return notes;
    }

    public boolean isRetired() {
        return retired.get();
    }

    public void setRetired(boolean retired) {
        this.retired.set(retired);
    }

    public BooleanProperty retiredProperty() {
        return retired;
    }

    public String getEffectiveStatus(LocalDate date) {
        Objects.requireNonNull(date, "Status date must not be null.");
        if (isMaintenanceRequired()
                && getNextMaintenanceDate() != null
                && !getNextMaintenanceDate().isAfter(date)) {
            return "Under Maintenance";
        }
        return getStatus();
    }

    public boolean isDueSoon(LocalDate date, int warningDays) {
        Objects.requireNonNull(date, "Alert date must not be null.");
        if (!isMaintenanceRequired() || isRetired() || getNextMaintenanceDate() == null || warningDays < 0) {
            return false;
        }
        LocalDate due = getNextMaintenanceDate();
        return due.isAfter(date) && !due.isAfter(date.plusDays(warningDays));
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}