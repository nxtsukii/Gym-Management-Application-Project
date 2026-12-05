package com.gym.app.controllers;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Objects;

import com.gym.app.database.DatabaseConnection;
import com.gym.app.models.CheckInRecord;
import com.gym.app.models.Member;
import com.gym.app.models.Membership;
import com.gym.app.repository.JdbcAttendanceRepository;
import com.gym.app.repository.JdbcMemberRepository;
import com.gym.app.repository.JdbcMembershipRepository;
import com.gym.app.services.CheckInService;
import com.gym.app.services.MemberService;
import com.gym.app.services.MembershipService;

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
    private MemberService memberService;
    private CheckInService checkInService;

    @FXML
    public void initialize() {
        try {
            DatabaseConnection databaseConnection = new DatabaseConnection();
            memberService = new MemberService(new JdbcMemberRepository(databaseConnection));
            MembershipService membershipService = new MembershipService(
                    new JdbcMembershipRepository(databaseConnection));
            checkInService = new CheckInService(new JdbcAttendanceRepository(databaseConnection));
            members.setAll(memberService.findAllMembers().stream()
                    .map(DatabaseModelMapper::toUi)
                    .toList());
            memberships.setAll(membershipService.findAllMemberships().stream()
                    .map(DatabaseModelMapper::toUi)
                    .toList());
            checkInRecords.setAll(checkInService.findAllCheckIns().stream()
                    .map(DatabaseModelMapper::toUi)
                    .toList());
        } catch (SQLException | RuntimeException e) {
            contentArea.getChildren().setAll(
                    createPlaceholderCard("Database Unavailable",
                            "Unable to load application data: " + e.getMessage()));
            return;
        }
        handleShowMemberManagement();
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
                memberController.setSharedData(members, memberService);
            } else if (controller instanceof CheckInController checkInController) {
                checkInController.setSharedData(
                        members, memberships, checkInRecords, checkInService);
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
