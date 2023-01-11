package de.uniheidelberg.ziti.configdb.views;

import java.util.Map;

import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.util.Callback;
import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.DBBranchHistory;
import de.uniheidelberg.ziti.configdb.models.DBCommitInfo;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;

public class SelectRevisionInDBDialog extends Dialog<DBCommitInfo>
{
    private CheckBox btnLatest;
    private TextField searchText;
    private TableView<String> resultTable;
    private TableView<DBCommitInfo> revisionTable;
    private final DBFileInfo file;
    private Map<String, DBBranchHistory> revisions;

    class CommitCellFactory<T> implements
            Callback<TableColumn<DBCommitInfo, T>, TableCell<DBCommitInfo, T>>
    {
        @Override
        public TableCell<DBCommitInfo, T> call(
                TableColumn<DBCommitInfo, T> arg0)
        {
            final var tableCell = new TableCell<DBCommitInfo, T>()
            {
                @Override
                protected void updateItem(T item, boolean empty)
                {
                    super.updateItem(item, empty);

                    if (!empty && (null != this.getTableRow().getItem()))
                    {
                        this.setText(item.toString());
                        final var info = this.getTableRow().getItem();
                        final var comment = info.getComment();
                        this.setTooltip(new Tooltip(comment));
                    }
                    else
                    {
                        this.setText(null);
                        this.setTooltip(null);
                    }
                }
            };
            return tableCell;
        }
    }

    public SelectRevisionInDBDialog(final DBFileInfo file)
    {
        super();
        this.file = file;

        setTitle(Messages.SelectRevisionInDBDialog_Title);
        setHeaderText(String.format(Messages.SelectRevisionInDBDialog_Message,
                this.file.getFileName()));
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.OK).setDisable(true);

        final var layout = new GridPane();
        layout.setHgap(10);
        layout.setVgap(10);
        layout.setPadding(new Insets(10, 10, 10, 10));

        final var topRow = new HBox();
        layout.add(topRow, 0, 0, 2, 1);
        topRow.getChildren()
                .add(new Label(Messages.SelectRevisionInDBDialog_SearchLabel));

        this.searchText = new TextField();
        topRow.getChildren().add(this.searchText);
        this.searchText.setText("%"); //$NON-NLS-1$
        HBox.setHgrow(this.searchText, Priority.SOMETIMES);

        final var searchButton = new Button();
        topRow.getChildren().add(searchButton);
        searchButton.setText(Messages.SelectRevisionInDBDialog_SearchButton);
        searchButton.setOnAction((ev) -> search());

        this.resultTable = new TableView<>();
        layout.add(this.resultTable, 0, 1, 1, 2);

        final var col1 = new TableColumn<String, String>(
                Messages.SelectRevisionInDBDialog_BranchColumn);
        col1.setPrefWidth(250);
        col1.setCellValueFactory(
                rev -> new SimpleStringProperty(rev.getValue()));
        this.resultTable.getColumns().add(col1);

        this.resultTable.getSelectionModel().selectedItemProperty()
                .addListener((nd) -> {
                    if (null == nd)
                    {
                        return;
                    }
                    final var item = this.resultTable.getSelectionModel()
                            .getSelectedItem();
                    final var commits = SelectRevisionInDBDialog.this.revisions
                            .get(item);
                    SelectRevisionInDBDialog.this.revisionTable
                            .setItems(FXCollections
                                    .observableArrayList(commits.getCommits()));
                    SelectRevisionInDBDialog.this.revisionTable
                            .getSelectionModel().select(0);
                });
        this.resultTable.setItems(null);

        this.btnLatest = new CheckBox(
                Messages.SelectRevisionInDBDialog_LatestButton);
        layout.add(this.btnLatest, 1, 1);
        this.btnLatest.setDisable(true);
        this.btnLatest.selectedProperty()
                .addListener((obs, oldval,
                        newval) -> SelectRevisionInDBDialog.this.revisionTable
                                .setDisable(newval));

        this.revisionTable = new TableView<>();
        layout.add(this.revisionTable, 1, 2);
        this.revisionTable.setPrefHeight(100);
        final var colR1 = new TableColumn<DBCommitInfo, Number>(
                Messages.SelectRevisionInDBDialog_CommitIdColumn);
        this.revisionTable.getColumns().add(colR1);
        colR1.setPrefWidth(100);
        colR1.setCellValueFactory(
                ci -> new SimpleLongProperty(ci.getValue().getId()));
        colR1.setCellFactory(new CommitCellFactory<>());
        final var colR2 = new TableColumn<DBCommitInfo, String>(
                Messages.SelectRevisionInDBDialog_DateColumn);
        this.revisionTable.getColumns().add(colR2);
        colR2.setPrefWidth(150);
        colR2.setCellValueFactory(ci -> new SimpleStringProperty(
                ci.getValue().getTimestamp().toString()));
        colR2.setCellFactory(new CommitCellFactory<>());

        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    protected DBCommitInfo buttonPressed(ButtonType button)
    {
        if (button != ButtonType.OK)
        {
            return null;
        }
        if (this.btnLatest.isSelected())
        {
            return this.revisionTable.getItems().get(0);
        }
        else
        {
            return this.revisionTable.getSelectionModel().getSelectedItem();
        }
    }

    void search()
    {
        try (DBReader reader = new DBReader())
        {
            String pattern = this.searchText.getText();
            if (pattern.isEmpty())
            {
                pattern = "%"; //$NON-NLS-1$
            }
            this.revisions = reader.getRevisions(this.file, pattern);
            final boolean ok = !this.revisions.isEmpty();
            this.btnLatest.setDisable(!ok);
            this.revisionTable.setDisable(true);
            this.resultTable.setDisable(!ok);
            getDialogPane().lookupButton(ButtonType.OK).setDisable(!ok);
            if (ok)
            {
                this.resultTable.setItems(FXCollections
                        .observableArrayList(this.revisions.keySet()));
                this.resultTable.getSelectionModel().select(0);
                this.btnLatest.setSelected(true);
                // setErrorMessage(null);
            }
            else
            {
                this.resultTable.setItems(null);
                this.revisionTable.setItems(null);
                // setErrorMessage(
                // Messages.SelectRevisionInDBDialog_NoResultsError);
            }
        }
        catch (final Exception e)
        {
            // setErrorMessage(e.getMessage());
        }
    }

}
