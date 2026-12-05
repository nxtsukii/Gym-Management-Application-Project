package com.gym.app.controllers;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Objects;

import com.gym.app.models.CheckInRecord;
import com.gym.app.models.Member;
import com.gym.app.models.Membership;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import com.gym.app.utils.AlertUtil;
import com.gym.app.utils.SessionContext;

public class FrontDeskLayoutController {

    @FXML
    private Button memberManagementBtn;

    @FXML
    private Button checkInBtn;

    @FXML
    private Label headerTitleLabel;

    @FXML
    private Label headerSubtitleLabel;

    @FXML
    private StackPane contentArea;

    private final ObservableList<Member> members = FXCollections.observableArrayList();
    private final ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private final ObservableList<CheckInRecord> checkInRecords = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        loadSampleData();
        handleShowMemberManagement();
    }

    private void loadSampleData() {
        members.addAll(
                new Member(1001, "Nguyen Minh Anh", "0901234567", "anh.nguyen@email.com",
                        java.time.LocalDateTime.now().minusMonths(8)),
                new Member(1002, "Tran Quoc Bao", "0912345678", "bao.tran@email.com",
                        java.time.LocalDateTime.now().minusMonths(3)),
                new Member(1003, "Le Thu Ha", "0923456789", "ha.le@email.com",
                        java.time.LocalDateTime.now().minusMonths(12)),
                new Member(1004, "Pham Duc Huy", "0934567890", "huy.pham@email.com",
                        java.time.LocalDateTime.now().minusMonths(5)),
                new Member(1005, "Vo Khanh Linh", "0945678901", "linh.vo@email.com",
                        java.time.LocalDateTime.now().minusMonths(4)),
                new Member(1006, "Do Hoang Nam", "0956789012", "nam.do@email.com",
                        java.time.LocalDateTime.now().minusMonths(2)));

        LocalDate todayDate = LocalDate.now();
        checkInRecords.addAll(
                new CheckInRecord(1, 10001, todayDate.atTime(7, 45)),
                new CheckInRecord(2, 10004, todayDate.atTime(8, 20)),
                new CheckInRecord(3, 10002, todayDate.atTime(9, 5)));
        memberships.setAll(
                new Membership(10001, 1001, todayDate.minusMonths(2), todayDate.plusMonths(8),
                        BigDecimal.valueOf(2_880_000), true),
                new Membership(10002, 1002, todayDate.minusMonths(1), todayDate.plusDays(18),
                        BigDecimal.valueOf(300_000), true),
                new Membership(10003, 1003, todayDate.minusMonths(2), todayDate.minusDays(12),
                        BigDecimal.valueOf(810_000), true),
                new Membership(10004, 1004, todayDate.minusMonths(1), todayDate.plusMonths(5),
                        BigDecimal.valueOf(5_000_000), true),
                new Membership(10005, 1005, todayDate.minusMonths(2), todayDate.minusDays(45),
                        BigDecimal.valueOf(300_000), false),
                new Membership(10006, 1006, todayDate.minusDays(10), todayDate.plusMonths(2),
                        BigDecimal.valueOf(810_000), true));
    }

    @FXML
    private void handleShowMemberManagement() {
        setActiveNav(memberManagementBtn);
        headerTitleLabel.setText("Member Management");
        headerSubtitleLabel.setText("View, search, register, edit, and manage gym members");
        loadContentOrPlaceholder(
                "/views/frontdesk/MemberManagementView.fxml",
                "Member Management",
                "MemberManagementView.fxml will be added in Step 2.");
    }

    @FXML
    private void handleShowCheckIn() {
        setActiveNav(checkInBtn);
        headerTitleLabel.setText("Member Check-in");
        headerSubtitleLabel.setText("Search members, verify membership status, and record check-ins");
        loadContentOrPlaceholder(
                "/views/frontdesk/CheckInView.fxml",
                "Member Check-in",
                "CheckInView.fxml will be added in Step 3.");
    }

    private void loadContentOrPlaceholder(String fxmlPath, String title, String placeholderText) {
        URL resource = getClass().getResource(fxmlPath);
        if (resource == null) {
            contentArea.getChildren().setAll(createPlaceholderCard(title, placeholderText));
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();

            Object controller = loader.getController();
            if (controller instanceof MemberManagementController memberController) {
                memberController.setMembers(members);
            } else if (controller instanceof CheckInController checkInController) {
                checkInController.setSharedData(members, memberships, checkInRecords);
            }

            contentArea.getChildren().setAll(view);
        } catch (IOException e) {
            contentArea.getChildren().setAll(
                    createPlaceholderCard("Unable to load screen", e.getMessage()));
        }
    }

    private VBox createPlaceholderCard(String title, String message) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");

        Label messageLabel = new Label(message);
        messageLabel.getStyleClass().add("card-subtitle");

        VBox card = new VBox(8.0, titleLabel, messageLabel);
        card.setAlignment(Pos.CENTER);
        card.setMaxWidth(460.0);
        card.setMaxHeight(160.0);
        card.getStyleClass().add("card");
        return card;
    }

    private void setActiveNav(Button activeButton) {
        memberManagementBtn.getStyleClass().setAll(
                activeButton == memberManagementBtn ? "nav-button-active" : "nav-button");
        checkInBtn.getStyleClass().setAll(
                activeButton == checkInBtn ? "nav-button-active" : "nav-button");
    }

    @FXML
    private void handleLogout() {
        SessionContext.clear();
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(getClass().getResource("/views/common/LoginView.fxml"),
                            "LoginView.fxml was not found"));
            Parent root = loader.load();
            Stage stage = (Stage) contentArea.getScene().getWindow();

            Scene scene = new Scene(root, 900, 620);
            scene.getStylesheets().add(Objects.requireNonNull(
                    getClass().getResource("/css/app.css"),
                    "app.css was not found").toExternalForm());

            stage.setMinWidth(520);
            stage.setMinHeight(500);
            stage.setWidth(900);
            stage.setHeight(620);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (IOException e) {
            AlertUtil.showError(
                    contentArea.getScene() != null ? contentArea.getScene().getWindow() : null,
                    "Logout Error",
                    "Unable to return to the login screen.");
        }
    }

    public ObservableList<Member> getMembers() {
        return members;
    }

    public ObservableList<CheckInRecord> getCheckInRecords() {
        return checkInRecords;
    }
}
