package com.gym.app.controllers;

import java.time.LocalDateTime;

import com.gym.app.models.Member;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class MemberFormDialogController {

    @FXML private Label dialogTitleLabel;
    @FXML private Label dialogSubtitleLabel;
    @FXML private TextField memberIdField;
    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private Label validationLabel;
    @FXML private Button saveButton;

    private Member editingMember;
    private Member resultMember;
    private boolean saved;

    public void setupForAdd() {
        editingMember = null;
        resultMember = null;
        saved = false;
        dialogTitleLabel.setText("Add New Member");
        dialogSubtitleLabel.setText("Enter the member details below.");
        saveButton.setText("Add Member");
        memberIdField.setText("Assigned when saved");
        memberIdField.setDisable(true);
        fullNameField.clear();
        phoneField.clear();
        emailField.clear();
        hideValidation();
    }

    public void setupForEdit(Member member) {
        editingMember = member;
        resultMember = null;
        saved = false;
        dialogTitleLabel.setText("Edit Member");
        dialogSubtitleLabel.setText("Update the member details below.");
        saveButton.setText("Save Changes");
        memberIdField.setText(Integer.toString(member.getMemberId()));
        memberIdField.setDisable(true);
        fullNameField.setText(member.getFullName());
        phoneField.setText(member.getPhone());
        emailField.setText(member.getEmail());
        hideValidation();
    }

    @FXML
    private void handleSave() {
        String fullName = fullNameField.getText() == null ? "" : fullNameField.getText().trim();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
        String email = emailField.getText() == null ? "" : emailField.getText().trim();

        if (fullName.isEmpty()) {
            showValidation("Full name is required.");
            return;
        }
        if (!phone.matches("[0-9+\\-\\s]{8,15}")) {
            showValidation("Enter a valid phone number (8 to 15 digits).");
            return;
        }
        if (!email.isEmpty() && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            showValidation("Enter a valid email address.");
            return;
        }

        if (editingMember == null) {
            resultMember = new Member(
                    0,
                    fullName,
                    phone,
                    email.isEmpty() ? null : email,
                    LocalDateTime.now());
        } else {
            resultMember = new Member(
                    editingMember.getMemberId(),
                    fullName,
                    phone,
                    email.isEmpty() ? null : email,
                    editingMember.getJoinedAt());
        }

        saved = true;
        closeDialog();
    }

    @FXML
    private void handleCancel() {
        saved = false;
        resultMember = null;
        closeDialog();
    }

    public boolean isSaved() {
        return saved;
    }

    public Member getResultMember() {
        return resultMember;
    }

    private void showValidation(String message) {
        validationLabel.setText(message);
        validationLabel.setManaged(true);
        validationLabel.setVisible(true);
    }

    private void hideValidation() {
        validationLabel.setText("");
        validationLabel.setManaged(false);
        validationLabel.setVisible(false);
    }

    private void closeDialog() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }
}
