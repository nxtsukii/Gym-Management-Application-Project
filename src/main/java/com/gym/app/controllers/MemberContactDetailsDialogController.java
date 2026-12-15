package com.gym.app.controllers;

import java.util.Objects;

import com.gym.app.models.Member;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class MemberContactDetailsDialogController {

    @FXML
    private Label memberNameLabel;
    @FXML
    private Label memberIdLabel;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField emailField;
    @FXML
    private Button closeButton;

    public void setMember(Member member) {
        Objects.requireNonNull(member, "Member must not be null.");
        String memberName = member.getFullName();
        memberNameLabel.setText(memberName == null || memberName.isBlank()
                ? "Member " + member.getMemberId()
                : memberName);
        memberIdLabel.setText(Integer.toString(member.getMemberId()));
        phoneField.setText(displayContact(member.getPhone()));
        emailField.setText(displayContact(member.getEmail()));
    }

    static String displayContact(String value) {
        return value == null || value.isBlank() ? "Not provided" : value;
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}
