package com.gym.app.models;

import java.time.LocalDate;
import java.util.Objects;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Equipment {

    private final StringProperty equipmentId = new SimpleStringProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty category = new SimpleStringProperty();
    private final StringProperty brandModel = new SimpleStringProperty();
    private final StringProperty serialNumber = new SimpleStringProperty();
    private final StringProperty locationZone = new SimpleStringProperty();
    private final ObjectProperty<LocalDate> purchaseDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> lastMaintenanceDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDate> nextMaintenanceDate = new SimpleObjectProperty<>();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty notes = new SimpleStringProperty();

    // Preserve 10-argument constructor for backward compatibility
    public Equipment(String equipmentId,
            String name,
            String category,
            String brandModel,
            String serialNumber,
            String locationZone,
            LocalDate purchaseDate,
            LocalDate lastMaintenanceDate,
            String status,
            String notes) {
        this(equipmentId, name, category, brandModel, serialNumber, locationZone,
                purchaseDate, lastMaintenanceDate, null, status, notes);
    }

    public Equipment(String equipmentId,
            String name,
            String category,
            String brandModel,
            String serialNumber,
            String locationZone,
            LocalDate purchaseDate,
            LocalDate lastMaintenanceDate,
            LocalDate nextMaintenanceDate,
            String status,
            String notes) {
        setEquipmentId(equipmentId);
        setName(name);
        setCategory(category);
        setBrandModel(brandModel);
        setSerialNumber(serialNumber);
        setLocationZone(locationZone);
        setPurchaseDate(purchaseDate);
        setLastMaintenanceDate(lastMaintenanceDate);
        setNextMaintenanceDate(nextMaintenanceDate);
        setStatus(status);
        setNotes(notes);
    }

    public String getEquipmentId() {
        return equipmentId.get();
    }

    public void setEquipmentId(String equipmentId) {
        this.equipmentId.set(requireText(equipmentId, "Equipment ID"));
    }

    public StringProperty equipmentIdProperty() {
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

    public String getBrandModel() {
        return brandModel.get();
    }

    public void setBrandModel(String brandModel) {
        this.brandModel.set(requireText(brandModel, "Brand / Model"));
    }

    public StringProperty brandModelProperty() {
        return brandModel;
    }

    public String getSerialNumber() {
        return serialNumber.get();
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber.set(serialNumber == null ? "" : serialNumber.trim());
    }

    public StringProperty serialNumberProperty() {
        return serialNumber;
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

    public LocalDate getPurchaseDate() {
        return purchaseDate.get();
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate.set(Objects.requireNonNull(purchaseDate, "Purchase date must not be null."));
    }

    public ObjectProperty<LocalDate> purchaseDateProperty() {
        return purchaseDate;
    }

    public LocalDate getLastMaintenanceDate() {
        return lastMaintenanceDate.get();
    }

    public void setLastMaintenanceDate(LocalDate lastMaintenanceDate) {
        if (lastMaintenanceDate != null && getPurchaseDate() != null
                && lastMaintenanceDate.isBefore(getPurchaseDate())) {
            throw new IllegalArgumentException("Last maintenance date cannot be earlier than purchase date.");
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
            if (getPurchaseDate() != null && nextMaintenanceDate.isBefore(getPurchaseDate())) {
                throw new IllegalArgumentException("Next maintenance date cannot be earlier than purchase date.");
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

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank.");
        }
        return value.trim();
    }
}