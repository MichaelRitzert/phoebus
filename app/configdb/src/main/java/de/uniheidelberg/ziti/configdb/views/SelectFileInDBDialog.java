package de.uniheidelberg.ziti.configdb.views;

import java.util.List;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;

public class SelectFileInDBDialog extends Dialog<DBFileInfo>
{
    private TextField searchText;
    private TableView<DBFileInfo> resultTable;

    public SelectFileInDBDialog()
    {
        super();

        setTitle(Messages.SelectFileInDBDialog_Title);
        setHeaderText(Messages.SelectFileInDBDialog_Message);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.OK).setDisable(true);

        final var layout = new GridPane();
        layout.setHgap(10);
        layout.setVgap(10);
        layout.setPadding(new Insets(20, 150, 10, 10));

        layout.add(new Label(Messages.SelectFileInDBDialog_SearchLabel), 0, 0);

        this.searchText = new TextField();
        layout.add(this.searchText, 1, 0);
        this.searchText.setText("%"); //$NON-NLS-1$
        // this.searchText.setLayoutData(new
        // GridData(GridData.FILL_HORIZONTAL));

        final Button searchButton = new Button();
        layout.add(searchButton, 2, 0);
        searchButton.setText(Messages.SelectFileInDBDialog_SearchButton);
        searchButton.setOnAction(e -> search());

        this.resultTable = new TableView<>();
        layout.add(this.resultTable, 0, 1, 3, 1);
        this.resultTable.setDisable(true);

        final var col1 = new TableColumn<DBFileInfo, String>(
                Messages.SelectFileInDBDialog_ColumnName);
        // ColumnViewerToolTipSupport.enableFor(this.resultTable);
        col1.setPrefWidth(400);
        this.resultTable.getColumns().add(col1);
        col1.setCellValueFactory(dbfi -> new SimpleStringProperty(
                dbfi.getValue().getFileName()));
        // public String getToolTipText(Object element)
        // {
        // return ((DBFileInfo) element).getDescription();
        // }

        this.resultTable.setItems(null);

        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    private DBFileInfo buttonPressed(ButtonType button)
    {
        if (button != ButtonType.OK)
        {
            return null;
        }
        return this.resultTable.getSelectionModel().getSelectedItem();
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
            final List<DBFileInfo> result = reader.getFileListing(pattern);
            getDialogPane().lookupButton(ButtonType.OK)
                    .setDisable(result.isEmpty());
            this.resultTable.setDisable(result.isEmpty());
            if (result.isEmpty())
            {
                this.resultTable.setItems(null);
                // setErrorMessage(Messages.SelectFileInDBDialog_NoResultsError);
                return;
            }
            this.resultTable
                    .setItems(FXCollections.observableArrayList(result));
            this.resultTable.getSelectionModel().select(0);
            // setErrorMessage(null);
        }
        catch (final Exception e)
        {
            // setErrorMessage(e.getMessage());
        }
    }
}
