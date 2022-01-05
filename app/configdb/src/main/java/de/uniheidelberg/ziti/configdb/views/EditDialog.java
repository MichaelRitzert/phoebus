package de.uniheidelberg.ziti.configdb.views;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.FileChooser;
import javafx.scene.control.Dialog;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.CombinedValues;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;

public class EditDialog extends Dialog<Boolean>
{
    public class Entry
    {
        public String text;
        public LeafData leaf;
        public boolean dirty;

        public Entry(String text, LeafData leaf)
        {
            this.text = text;
            this.leaf = leaf;
            this.dirty = leaf.isDirty();
        }
    }

    CombinedValues oldValues;
    TableView<Entry> valueTable;
    MenuItem deleteLeafAction;
    MenuItem editLeafAction;
    MenuItem historyAction;
    MenuItem loadCDataAction;
    MenuItem saveCDataAction;

    public EditDialog(CombinedValues oldValue)
    {
        super();

        getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE);

        this.oldValues = oldValue;

        this.historyAction = new MenuItem("History...");
        this.historyAction.setOnAction((ev) -> {
            try
            {
                final var e = EditDialog.this.valueTable.getSelectionModel()
                        .getSelectedItem();
                if (null == e)
                {
                    return;
                }
                // when the data has been changed, look at the last entry
                // into the DB.
                final Optional<Long> leafId = e.leaf.isDirty()
                        ? e.leaf.getPredecessor()
                        : e.leaf.getId();
                if (!leafId.isPresent())
                {
                    final var dlg = new Alert(AlertType.ERROR);
                    dlg.setHeaderText("Cannot display history");
                    dlg.setContentText("Leaf has not been committed, yet.");
                    dlg.showAndWait();
                    return;
                }
                try (final var dbr = new DBReader())
                {
                    final List<NodeHistoryEntry> history = dbr
                            .getLeafHistory(leafId.get());
                    final HistoryDialog dlg = new HistoryDialog(
                            e.leaf.getNodePathAndName(), history);
                    dlg.showAndWait();
                }
            }
            catch (final Exception e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        });
        this.historyAction.setDisable(true);

        this.loadCDataAction = new MenuItem("Load CDATA...");
        this.loadCDataAction.setOnAction((ev) -> {
            final var fd = new FileChooser();
            fd.setTitle("Select CDATA content");
            fd.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(
                    Messages.ConfigDBView_XMLfiles, "*.xml"));

            final File pathToFile = fd.showOpenDialog(null /* TODO */);
            if (null == pathToFile)
            {
                return;
            }

            final var e = EditDialog.this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == e)
            {
                return;
            }
            final Path path = Paths.get(pathToFile.getAbsolutePath());
            if (!(e.leaf instanceof CDataLeafData))
            {
                return;
            }
            final CDataLeafData leaf = (CDataLeafData) e.leaf;
            try
            {
                final byte[] data = Files.readAllBytes(path);
                leaf.set(data);
            }
            catch (final Exception e1)
            {
                // TODO Auto-generated catch block
                e1.printStackTrace();
            }

        });

        this.saveCDataAction = new MenuItem("Save CDATA...");
        this.saveCDataAction.setOnAction((ev) -> {
            final var fd = new FileChooser();
            fd.setTitle("Select CDATA output file");
            fd.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(
                    Messages.ConfigDBView_XMLfiles, "*.xml"));

            final File pathToFile = fd.showSaveDialog(null); // TODO: set parent
            if (null == pathToFile)
            {
                return;
            }
            final var e = EditDialog.this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == e)
            {
                return;
            }
            if (!(e.leaf instanceof CDataLeafData))
            {
                return;
            }
            final CDataLeafData leaf = (CDataLeafData) e.leaf;
            final Path path = Paths.get(pathToFile.getAbsolutePath());
            try
            {
                Files.write(path, leaf.get());
            }
            catch (final Exception e1)
            {
                // TODO Auto-generated catch block
                e1.printStackTrace();
            }
        });

        this.editLeafAction = new MenuItem("Edit...");
        this.editLeafAction.setOnAction((ev) -> {
            final var e = EditDialog.this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == e)
            {
                return;
            }

            final EditLeafDialog dlg = new EditLeafDialog(e.leaf, false);
            final var newNode = dlg.showAndWait();
            if (newNode.isEmpty())
            {
                return;
            }
            e.leaf.getParent().replaceChild(e.leaf, newNode.get());
            EditDialog.this.oldValues.replaceNode(e.leaf, newNode.get());
            e.leaf = newNode.get();
            EditDialog.this.valueTable.refresh();
        });
        this.editLeafAction.setDisable(true);

        this.deleteLeafAction = new MenuItem("Delete");
        this.deleteLeafAction.setOnAction((ev) -> {
            final var e = EditDialog.this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == e)
            {
                return;
            }
            final LeafData nd = e.leaf;
            final NodeData parent = nd.getParent();
            parent.removeChild(nd);
            EditDialog.this.oldValues.removeNode(nd);
            EditDialog.this.valueTable.refresh();
        });
        this.deleteLeafAction.setDisable(true);

        setTitle(Messages.EditDialog_Title);
        setHeaderText(String.format(Messages.EditDialog_Message,
                this.oldValues.key, this.oldValues.root.getNodePathAndName()));

        final var layout = new GridPane();
        getDialogPane().setContent(layout);

        this.valueTable = new TableView<>();
        layout.add(this.valueTable, 0, 0);

        class NameAndDirty
        {
            public String name;
            public boolean dirty;
        }

        final var col1 = new TableColumn<Entry, NameAndDirty>(
                Messages.ConfigDBView_ColumnName);
        this.valueTable.getColumns().add(col1);
        col1.setPrefWidth(400);
        col1.setCellValueFactory(e -> {
            final var nd = new NameAndDirty();
            nd.name = e.getValue().text;
            nd.dirty = e.getValue().dirty;
            return new SimpleObjectProperty<>(nd);
        });
        col1.setCellFactory(col -> {
            TableCell<Entry, NameAndDirty> cell = new TableCell<>();
            cell.itemProperty().addListener((observableValue, o, newValue) -> {
                if (newValue != null)
                {
                    cell.setText(newValue.name);
                    if (newValue.dirty)
                    {
                        cell.setStyle("-fx-font-style: italic"); //$NON-NLS-1$
                    }
                    else
                    {
                        cell.setStyle("-fx-font-style: normal"); //$NON-NLS-1$
                    }
                }
                else
                {
                    cell.setText("");
                    cell.setStyle("-fx-font-style: normal"); //$NON-NLS-1$
                }
            });
            return cell;
        });

        final var col2 = new TableColumn<Entry, String>(
                Messages.ConfigDBView_ColumnType);
        this.valueTable.getColumns().add(col2);
        col2.setPrefWidth(80);
        col2.setCellValueFactory(
                (e) -> new SimpleStringProperty(e.getValue().leaf.type()));

        final var col3 = new TableColumn<Entry, String>(
                Messages.ConfigDBView_ColumnValue);
        this.valueTable.getColumns().add(col3);
        col3.setPrefWidth(100);
        col3.setCellValueFactory(
                (e) -> new SimpleStringProperty(e.getValue().leaf.toString()));
        // col3.setEditingSupport(new LeafEditingSupport(this.valueTable));

        final var col4 = new TableColumn<Entry, String>(
                Messages.ConfigDBView_ColumnUnit);
        this.valueTable.getColumns().add(col4);
        col4.setPrefWidth(50);
        col4.setCellValueFactory(
                (e) -> new SimpleStringProperty(e.getValue().leaf.getUnit()));

        this.valueTable
                .setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        this.valueTable.setItems(prepareData(this.oldValues));

        // Set context menu on row, but use a binding to make it only show for
        // non-empty rows:
        final var contextMenu = new ContextMenu();
        contextMenu.getItems().add(this.editLeafAction);
        contextMenu.getItems().add(this.deleteLeafAction);
        contextMenu.getItems().add(this.historyAction);
        contextMenu.getItems().add(new SeparatorMenuItem());
        contextMenu.getItems().add(this.loadCDataAction);
        contextMenu.getItems().add(this.saveCDataAction);
        this.valueTable.setContextMenu(contextMenu);

        this.valueTable.setOnContextMenuRequested((ev) -> {
            final var e = EditDialog.this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == e)
            {
                this.historyAction.setDisable(true);
                this.editLeafAction.setDisable(true);
                this.deleteLeafAction.setDisable(true);
            }
            else
            {
                this.historyAction.setDisable(false);
                this.editLeafAction.setDisable(false);
                this.deleteLeafAction.setDisable(false);
            }

            if ((null != e) && e.leaf instanceof CDataLeafData)
            {
                this.loadCDataAction.setDisable(false);
                this.saveCDataAction.setDisable(false);
            }
            else
            {
                this.loadCDataAction.setDisable(true);
                this.saveCDataAction.setDisable(true);
            }
        });
    }

    ObservableList<Entry> prepareData(CombinedValues cv)
    {
        final List<Entry> ret = new ArrayList<>();
        final String rootpath = cv.root.getNodePathAndName();
        for (final var e : cv.all_entries.entrySet())
        {
            for (final LeafData leaf : e.getValue())
            {
                final String path = leaf.getNodePathAndName();
                ret.add(new Entry("..." + path.substring(rootpath.length()), //$NON-NLS-1$
                        leaf));
            }
        }
        return FXCollections.observableArrayList(ret);
    }

}
