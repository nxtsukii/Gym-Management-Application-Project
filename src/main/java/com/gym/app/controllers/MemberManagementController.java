package com.gym.app.controllers;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import com.gym.app.models.Member;
import com.gym.app.services.MemberService;
import com.gym.app.utils.SearchText;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class MemberManagementController {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private TextField searchField;
    @FXML private Label feedbackBanner;
    @FXML private Label memberCountLabel;
    @FXML private TableView<Member> memberTable;
    @FXML private TableColumn<Member, Integer> idColumn;
    @FXML private TableColumn<Member, String> nameColumn;
    @FXML private TableColumn<Member, String> phoneColumn;
    @FXML private TableColumn<Member, String> emailColumn;
    @FXML private TableColumn<Member, String> joinedAtColumn;
    @FXML private Label emptyDetailsLabel;
    @FXML private VBox detailsBox;
    @FXML private Label detailIdLabel;
    @FXML private Label detailNameLabel;
    @FXML private Label detailPhoneLabel;
    @FXML private Label detailEmailLabel;
    @FXML private Label detailJoinedAtLabel;
    @FXML private Button editButton;

    private ObservableList<Member> members = FXCollections.observableArrayList();
    private FilteredList<Member> filteredMembers;
    private MemberService memberService;

    @FXML
    public void initialize() {
        setupTableColumns();
        memberTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        memberTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSelection, newSelection) -> updateDetailsPanel(newSelection));
        bindTableData();
    }

    public void setMembers(ObservableList<Member> sharedMembers) {
        members = sharedMembers != null ? sharedMembers : FXCollections.observableArrayList();
        bindTableData();
    }

    public void setSharedData(ObservableList<Member> sharedMembers) {
        setMembers(sharedMembers);
    }

    public void setSharedData(ObservableList<Member> sharedMembers, MemberService service) {
        setMembers(sharedMembers);
        memberService = Objects.requireNonNull(service, "Member service must not be null.");
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(cellData ->
                new ReadOnlyObjectWrapper<>(cellData.getValue().getMemberId()));
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().fullNameProperty());
        phoneColumn.setCellValueFactory(cellData -> cellData.getValue().phoneProperty());
        emailColumn.setCellValueFactory(cellData -> cellData.getValue().emailProperty());
        joinedAtColumn.setCellValueFactory(cellData ->
                javafx.beans.binding.Bindings.createStringBinding(
                        () -> cellData.getValue().getJoinedAt() == null
                                ? "-"
                                : DATE_TIME_FORMATTER.format(cellData.getValue().getJoinedAt()),
                        cellData.getValue().joinedAtProperty()));
    }

    private void bindTableData() {
        filteredMembers = new FilteredList<>(members, member -> true);
        SortedList<Member> sortedMembers = new SortedList<>(filteredMembers);
        sortedMembers.comparatorProperty().bind(memberTable.comparatorProperty());
        memberTable.setItems(sortedMembers);
        updateMemberCount();
    }

    @FXML
    private void handleSearch() {
        String query = SearchText.normalize(searchField.getText()).trim();
        filteredMembers.setPredicate(member -> matchesMemberSearch(member, query));
        updateMemberCount();
        if (!query.isEmpty() && filteredMembers.isEmpty()) {
            showBanner("No members matched \"" + searchField.getText().trim() + "\".", "banner-warning");
        } else {
            hideBanner();
        }
    }

    static boolean matchesMemberSearch(Member member, String rawQuery) {
        if (member == null) {
            return false;
        }
        String query = SearchText.normalize(rawQuery).trim();
        return query.isEmpty()
                || Integer.toString(member.getMemberId()).contains(query)
                || SearchText.contains(member.getFullName(), query)
                || SearchText.contains(member.getPhone(), query)
                || SearchText.contains(member.getEmail(), query);
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        filteredMembers.setPredicate(member -> true);
        updateMemberCount();
        hideBanner();
    }

    @FXML
    private void handleAddMember() {
        Member draft = openMemberDialog(null);
        if (draft == null) {
            return;
        }
        try {
            com.gym.app.domain.Member created = memberService.createMember(
                    draft.getFullName(), draft.getPhone(), draft.getEmail());
            Member savedMember = DatabaseModelMapper.toUi(created);
            members.add(savedMember);
            handleReset();
            memberTable.getSelectionModel().select(savedMember);
            showBanner("Member " + savedMember.getMemberId() + " ("
                    + savedMember.getFullName() + ") was added.", "banner-success");
        } catch (SQLException | RuntimeException e) {
            showBanner("Unable to save member: " + e.getMessage(), "banner-error");
        }
    }

    @FXML
    private void handleEditMember() {
        Member selected = memberTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showBanner("Select a member first to edit.", "banner-warning");
            return;
        }
        Member updated = openMemberDialog(selected);
        if (updated == null) {
            return;
        }
        try {
            memberService.updateMemberProfile(DatabaseModelMapper.toDomain(updated));
            selected.setFullName(updated.getFullName());
            selected.setPhone(updated.getPhone());
            selected.setEmail(updated.getEmail());
            memberTable.refresh();
            updateDetailsPanel(selected);
            showBanner("Member " + selected.getMemberId() + " (" + selected.getFullName() + ") was updated.",
                    "banner-success");
        } catch (SQLException | RuntimeException e) {
            showBanner("Unable to update member: " + e.getMessage(), "banner-error");
        }
    }

    private Member openMemberDialog(Member memberToEdit) {
        URL resource = getClass().getResource("/views/frontdesk/MemberFormDialog.fxml");
        URL stylesheet = getClass().getResource("/css/app.css");
        if (resource == null || stylesheet == null) {
            showBanner("Unable to open the member form.", "banner-error");
            return null;
        }
        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            MemberFormDialogController controller = loader.getController();
            if (memberToEdit == null) {
                controller.setupForAdd();
            } else {
                controller.setupForEdit(memberToEdit);
            }

            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.initOwner(memberTable.getScene().getWindow());
            dialogStage.setTitle(memberToEdit == null ? "Add New Member" : "Edit Member");
            dialogStage.setResizable(false);
            Scene scene = new Scene(root);
            scene.getStylesheets().add(stylesheet.toExternalForm());
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
            return controller.isSaved() ? controller.getResultMember() : null;
        } catch (IOException e) {
            showBanner("Unable to open member form dialog: " + e.getMessage(), "banner-error");
            return null;
        }
    }

    private void updateDetailsPanel(Member member) {
        boolean hasSelection = member != null;
        emptyDetailsLabel.setManaged(!hasSelection);
        emptyDetailsLabel.setVisible(!hasSelection);
        detailsBox.setManaged(hasSelection);
        detailsBox.setVisible(hasSelection);
        editButton.setDisable(!hasSelection);
        if (!hasSelection) {
            return;
        }
        detailIdLabel.setText(Integer.toString(member.getMemberId()));
        detailNameLabel.setText(member.getFullName());
        detailPhoneLabel.setText(member.getPhone());
        detailEmailLabel.setText(member.getEmail() == null ? "-" : member.getEmail());
        detailJoinedAtLabel.setText(member.getJoinedAt() == null
                ? "-"
                : DATE_TIME_FORMATTER.format(member.getJoinedAt()));
    }

    private void updateMemberCount() {
        int shown = filteredMembers == null ? 0 : filteredMembers.size();
        int total = members == null ? 0 : members.size();
        memberCountLabel.setText("Showing " + shown + " of " + total + " members");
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
}
