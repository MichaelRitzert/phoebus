package de.uniheidelberg.ziti.configdb.views;

import java.util.List;

import javafx.collections.FXCollections;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;

public class HistoryDialog extends Alert
{
    private final List<NodeHistoryEntry> data;
    private TableView<NodeHistoryEntry> tableViewer;
    private final String leafName;

    public HistoryDialog(String leafName, List<NodeHistoryEntry> data)
    {
        super(AlertType.INFORMATION);
        this.data = data;
        this.leafName = leafName;

        setTitle("Leaf History");
        setHeaderText(
                String.format("Commit history for leaf '%s'.", this.leafName));

        this.tableViewer = new TableView<>();
        this.getDialogPane().setContent(this.tableViewer);

        // ColumnViewerToolTipSupport.enableFor(this.tableViewer);

        final var col1 = new TableColumn<NodeHistoryEntry, String>("Date");
        this.tableViewer.getColumns().add(col1);
        col1.setPrefWidth(150);
        col1.setCellValueFactory(nh -> new SimpleStringProperty(
                nh.getValue().commitTime.toString()));

        // @Override
        // public String getToolTipText(Object element)
        // {
        // final NodeHistoryEntry e = (NodeHistoryEntry) element;
        // return String.format("On branch '%s' in file '%s'.",
        // e.branchName, e.fileName);
        // }

        final var col2 = new TableColumn<NodeHistoryEntry, String>("User");
        this.tableViewer.getColumns().add(col2);
        col2.setPrefWidth(100);
        col2.setCellValueFactory(
                nh -> new SimpleStringProperty(nh.getValue().commitUser));

        final var col3 = new TableColumn<NodeHistoryEntry, String>("Value");
        this.tableViewer.getColumns().add(col3);
        col3.setPrefWidth(100);
        col3.setCellValueFactory(
                nh -> new SimpleStringProperty(nh.getValue().value()));

        final var col4 = new TableColumn<NodeHistoryEntry, String>("Comment");
        this.tableViewer.getColumns().add(col4);
        col4.setPrefWidth(200);
        col3.setCellValueFactory(
                nh -> new SimpleStringProperty(nh.getValue().commitComment));

        this.tableViewer.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        this.tableViewer.setItems(FXCollections.observableArrayList(this.data));
    }
}
