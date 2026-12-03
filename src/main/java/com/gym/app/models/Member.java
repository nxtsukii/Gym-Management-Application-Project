package com.gym.app.models;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDateTime;

public class Member {

    private final ObjectProperty<Integer> memberId = new SimpleObjectProperty<>();
    private final StringProperty fullName = new SimpleStringProperty();
    private final StringProperty phone = new SimpleStringProperty();
    private final StringProperty email = new SimpleStringProperty();
    private final ObjectProperty<LocalDateTime> joinedAt = new SimpleObjectProperty<>();

    public Member(int memberId,
                  String fullName,
                  String phone,
                  String email,
                  LocalDateTime joinedAt) {
        this.memberId.set(memberId);
        this.fullName.set(fullName);
        this.phone.set(phone);
        this.email.set(email);
        this.joinedAt.set(joinedAt);
    }

    public int getMemberId() {
        return memberId.get();
    }

    public void setMemberId(int memberId) {
        this.memberId.set(memberId);
    }

    public ObjectProperty<Integer> memberIdProperty() {
        return memberId;
    }

    public String getFullName() {
        return fullName.get();
    }

    public void setFullName(String fullName) {
        this.fullName.set(fullName);
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public String getPhone() {
        return phone.get();
    }

    public void setPhone(String phone) {
        this.phone.set(phone);
    }

    public StringProperty phoneProperty() {
        return phone;
    }

    public String getEmail() {
        return email.get();
    }

    public void setEmail(String email) {
        this.email.set(email);
    }

    public StringProperty emailProperty() {
        return email;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt.get();
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt.set(joinedAt);
    }

    public ObjectProperty<LocalDateTime> joinedAtProperty() {
        return joinedAt;
    }
}
