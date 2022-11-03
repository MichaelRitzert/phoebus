package de.uniheidelberg.ziti.configdb.views;

/**
 * This is the a program developed by ZITI Uni-Heidelberg.
 * It is a Configuration DB for usage with XML-files.
 * Once finished the program allows to easily modify old xml-configurations,
 * as well as configurations loaded from databases and lets you push them directly to EPICS.
 *
 * @author Michael Ritzert, Maximilian Klingmann
 * @version 1.0
 * @since 1.7
 *
 */

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.phoebus.framework.spi.AppDescriptor;
import org.phoebus.framework.spi.AppInstance;
import org.phoebus.ui.docking.DockItem;
import org.phoebus.ui.docking.DockPane;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Pair;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.CombinedValues;
import de.uniheidelberg.ziti.configdb.models.CommitMerger;
import de.uniheidelberg.ziti.configdb.models.ConfigurationChangeListener;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.Converter;
import de.uniheidelberg.ziti.configdb.models.DBCommitInfo;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LoadedConfiguration;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;
import de.uniheidelberg.ziti.configdb.models.TreeNodeData;

public class ConfigDBView implements AppInstance
{
    private final AppDescriptor app;

    /** Singleton instance maintained by {@link ConfigDBApp} */
    public static ConfigDBView INSTANCE = null;

    private static final Logger LOGGER = Logger
            .getLogger(ConfigDBView.class.getName());

    /** Have the user select a commit. */
    static Optional<DBCommitInfo> selectCommitId()
    {
        final var f = (new SelectFileInDBDialog()).showAndWait();
        if (f.isEmpty())
        {
            return Optional.empty();
        }
        return (new SelectRevisionInDBDialog(f.get())).showAndWait();
    }

    MenuItem cmdAddLeaf;
    MenuItem cmdAddNode;
    MenuItem cmdCompareTrees;
    MenuItem cmdDeleteNode;
    MenuItem cmdDuplicateTree;
    MenuItem cmdEditGroup;
    MenuItem cmdEditLeaf;
    MenuItem cmdEditNode;
    MenuItem cmdHistory;
    MenuItem cmdInfo;
    MenuItem cmdMergeCommit;
    MenuItem cmdNewFile;
    MenuItem cmdOpenDB;
    MenuItem cmdOpenXML;
    MenuItem cmdSaveDB;
    MenuItem cmdSaveXML;
    MenuItem cmdShowChanges;
    MenuItem cmdConvertASICData;

    MenuItem cmdValidate;
    TableView<CombinedValues> valueTable;

    TreeTableView<NodeData> treeViewer;
    private Menu tableContextMenuManager;
    private Menu treeContextMenuManager;
    private Menu fileMenu, commitMenu;

    private ConfigurationChangeListener rootChangeListener;

    public ConfigDBView(final AppDescriptor app)
    {
        LOGGER.info("Constructing view");
        this.app = app;

        LOGGER.info("Loading commit");
        final var info = new DBCommitInfo();
        info.setRootNodeId(785448);
        try
        {
            LoadedConfiguration.getInstance().loadFromDatabase(info);
        }
        catch (Exception e)
        {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        createActions(null /* TODO */);
        createMenu();

        final var vbox = new VBox();
        final var menuBar = new MenuBar();
        vbox.getChildren().add(menuBar);
        menuBar.getMenus().addAll(this.fileMenu, this.commitMenu);

        final var hbox = new HBox(); // TODO: was SashForm
        vbox.getChildren().add(hbox);
        VBox.setVgrow(hbox, Priority.ALWAYS);
        this.treeViewer = new TreeTableView<>();
        hbox.getChildren().add(this.treeViewer);
        HBox.setHgrow(this.treeViewer, Priority.ALWAYS);

        this.treeViewer.setRoot(null);

        this.valueTable = new TableView<>();
        hbox.getChildren().add(this.valueTable);
        this.valueTable.setItems(null);

        createTreeInitialSetup();
        createTableInitialSetup();
        createSelectionChangedListener();

        this.rootChangeListener = new ConfigurationChangeListener()
        {
            @Override
            public void treeChanged()
            {
                ConfigDBView.this.treeViewer.refresh();
                ConfigDBView.this.valueTable.refresh();
            }

            @Override
            public void nodeChanged(NodeData node)
            {
                treeChanged();
            }
        };

        final ConfigurationTree d = LoadedConfiguration.getInstance()
                .getCurrentTree();
        if (null != d)
        {
            setTreeRoot(d.rootNode());
            this.cmdSaveDB.setDisable(false);
            this.cmdSaveXML.setDisable(false);
            this.cmdInfo.setDisable(false);
            this.cmdMergeCommit.setDisable(false);
        }

        var tab = new DockItem(this, vbox);
        tab.addCloseCheck(() -> {
            INSTANCE = null;
            return CompletableFuture.completedFuture(true);
        });
        DockPane.getActiveDockPane().addTab(tab);
    }

    /**
     * This function creates all Button-Actions
     */
    public void createActions(final Window parent)
    {
        this.cmdNewFile = new MenuItem(Messages.ConfigDBView_CmdNewFile);
        this.cmdNewFile.setOnAction((ev) -> {
            ConfigurationTree tree = new ConfigurationTree();
            LoadedConfiguration.getInstance().replaceDocument(tree);
            ConfigDBView.this.setTreeRoot(tree.rootNode());
            ConfigDBView.this.cmdSaveDB.setDisable(false);
            ConfigDBView.this.cmdSaveXML.setDisable(false);
            ConfigDBView.this.cmdCompareTrees.setDisable(false);
            ConfigDBView.this.cmdShowChanges.setDisable(true);
            ConfigDBView.this.cmdValidate.setDisable(false);
            ConfigDBView.this.cmdInfo.setDisable(true);
        });

        this.cmdOpenXML = new MenuItem(Messages.ConfigDBView_CmdOpenXML);
        this.cmdOpenXML.setOnAction((ev) -> {
            final var fd = new FileChooser();
            fd.setTitle(Messages.ConfigDBView_SelectXML);
            fd.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(
                    Messages.ConfigDBView_XMLfiles, "*.xml"));

            final File pathToFile = fd.showOpenDialog(parent);
            if (null == pathToFile)
            {
                return;
            }

            try
            {
                LoadedConfiguration.getInstance()
                        .loadFromXML(pathToFile.getAbsolutePath());
                ConfigDBView.this.setTreeRoot(LoadedConfiguration.getInstance()
                        .getCurrentTree().rootNode());
                ConfigDBView.this.cmdSaveDB.setDisable(false);
                ConfigDBView.this.cmdSaveXML.setDisable(false);
                ConfigDBView.this.cmdCompareTrees.setDisable(false);
                ConfigDBView.this.cmdShowChanges.setDisable(true);
                ConfigDBView.this.cmdInfo.setDisable(true);
                ConfigDBView.this.cmdValidate.setDisable(false);
                ConfigDBView.this.cmdConvertASICData.setDisable(false);
            }
            catch (final Exception e)
            {
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_openXMLError);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
                return;
            }
        });

        this.cmdOpenDB = new MenuItem(Messages.ConfigDBView_CmdOpenDB);
        this.cmdOpenDB.setOnAction((ev) -> {
            final Optional<DBCommitInfo> commit = selectCommitId();
            if (!commit.isPresent())
            {
                return;
            }
            try
            {
                LoadedConfiguration.getInstance()
                        .loadFromDatabase(commit.get());
                ConfigDBView.this.setTreeRoot(LoadedConfiguration.getInstance()
                        .getCurrentTree().rootNode());
            }
            catch (final Exception e)
            {
                e.printStackTrace();
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_openDBError);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
                return;
            }
            ConfigDBView.this.cmdSaveDB.setDisable(false);
            ConfigDBView.this.cmdSaveXML.setDisable(false);
            ConfigDBView.this.cmdCompareTrees.setDisable(false);
            ConfigDBView.this.cmdShowChanges.setDisable(false);
            ConfigDBView.this.cmdValidate.setDisable(false);
            ConfigDBView.this.cmdInfo.setDisable(false);
            ConfigDBView.this.cmdMergeCommit.setDisable(false);
            ConfigDBView.this.cmdConvertASICData.setDisable(false);
        });

        this.cmdSaveXML = new MenuItem(Messages.ConfigDBView_CmdSaveXML);
        this.cmdSaveXML.setOnAction((ev) -> {
            if (!preSaveHook())
            {
                return;
            }

            final var fd = new FileChooser();
            fd.setTitle(Messages.ConfigDBView_SelectXML);
            fd.getExtensionFilters().addAll(new FileChooser.ExtensionFilter(
                    Messages.ConfigDBView_XMLfiles, "*.xml"));

            final File pathToFile = fd.showSaveDialog(null); // TODO: set parent
            try
            {
                LoadedConfiguration.getInstance()
                        .saveToXML(pathToFile.getAbsolutePath());
            }
            catch (final Exception e)
            {
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_saveXMLError);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        });
        this.cmdSaveXML.setDisable(true);

        this.cmdSaveDB = new MenuItem(Messages.ConfigDBView_CmdSaveDB);
        this.cmdSaveDB.setOnAction((ev) -> {
            if (!preSaveHook())
            {
                return;
            }
            // store a local copy. theoretically, the global information
            // could
            // change while executing the dialogs.
            final DBCommitInfo loadedCommit = LoadedConfiguration.getInstance()
                    .getCurrentCommit();
            final DBFileInfo file = (null == loadedCommit) ? null
                    : loadedCommit.getBranch().getFile();
            final SelectFileForCommitDialog dlg = new SelectFileForCommitDialog(
                    file);
            final var newFileInfoOptional = dlg.showAndWait();
            if (newFileInfoOptional.isEmpty())
            {
                return;
            }
            final var newFileInfo = newFileInfoOptional.get();
            final SelectBranchForCommitDialog dlg2 = new SelectBranchForCommitDialog(
                    newFileInfo.isNewFileRequested() ? null
                            : loadedCommit.getBranch());
            final var branchOptional = dlg2.showAndWait();
            if (branchOptional.isEmpty())
            {
                return;
            }
            final var branch = branchOptional.get();
            final GetCommitTextDialog dlg3 = new GetCommitTextDialog();
            var text = dlg3.showAndWait();
            if (text.isEmpty())
            {
                return;
            }
            // the data was saved in another way, or new data have been
            // loaded while the dialogs were shown.
            if ((null != loadedCommit) && !loadedCommit.equals(
                    LoadedConfiguration.getInstance().getCurrentCommit()))
            {
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_saveDBError);
                alert.setContentText(Messages.ConfigDBView_CommitInfoChanged);
                alert.showAndWait();
                return;
            }
            try
            {
                final String newFileName = newFileInfo.getNewFileName()
                        .orElse(null);
                final String newFileDescription = newFileInfo.getDescription()
                        .orElse(null);
                final String newBranchName = branch.getNewBranchName()
                        .orElse(null);
                final long newId = LoadedConfiguration.getInstance()
                        .saveToDatabase(dlg3.getComment(), newFileName,
                                newFileDescription, newBranchName);
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Information Dialog");
                alert.setHeaderText(Messages.ConfigDBView_saveDBOk);
                alert.setContentText(String
                        .format(Messages.ConfigDBView_saveDBOkMsg, newId));
                alert.showAndWait();
            }
            catch (final Exception e)
            {
                e.printStackTrace();
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_saveDBError);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
                return;
            }
        });
        this.cmdSaveDB.setDisable(true);

        this.cmdDeleteNode = new MenuItem(Messages.ConfigDBView_CmdDeleteNode);
        this.cmdDeleteNode.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var n = sel.getSelectedItem();
            if (LoadedConfiguration.getInstance().getCurrentTree()
                    .rootNode() == n.getValue())
            {
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_CannotDelete);
                alert.setContentText(Messages.ConfigDBView_CannotDeleteRoot);
                alert.showAndWait();
                return;
            }
            if (!n.isLeaf())
            {
                Alert alert = new Alert(AlertType.CONFIRMATION);
                alert.setTitle("Confirmation");
                alert.setHeaderText(Messages.ConfigDBView_ConfirmDelete);
                alert.setContentText(
                        String.format(Messages.ConfigDBView_DeleteRecursive,
                                n.getValue().getFullNodeName()));

                Optional<ButtonType> result = alert.showAndWait();
                if (result.get() != ButtonType.OK)
                {
                    // did not press OK
                    return;
                }
            }
            final NodeData p = n.getParent().getValue();
            p.removeChild(n.getValue());
            ConfigDBView.this.treeViewer.refresh();
        });

        this.cmdAddLeaf = new MenuItem(Messages.ConfigDBView_CmdAddLeaf);
        this.cmdAddLeaf.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var parentNode = sel.getSelectedItem();

            final EditLeafDialog dlg = new EditLeafDialog(null, true);
            var childNode = dlg.showAndWait();
            if (childNode.isEmpty())
            {
                return;
            }

            parentNode.getValue().addChild(childNode.get());
            ConfigDBView.this.valueTable.refresh();
        });

        this.cmdAddNode = new MenuItem(Messages.ConfigDBView_CmdAddNode);
        this.cmdAddNode.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var parentNode = sel.getSelectedItem();
            final var newNode = new NodeData();

            final EditNodeDialog dlg = new EditNodeDialog(newNode, true);
            var result = dlg.showAndWait();
            if (result.isEmpty())
            {
                return;
            }
            parentNode.getValue().addChild(newNode);
            ConfigDBView.this.treeViewer.refresh();
        });

        this.cmdEditNode = new MenuItem(Messages.ConfigDBView_CmdEditNode);
        this.cmdEditNode.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var node = sel.getSelectedItem().getValue();

            final EditNodeDialog dlg = new EditNodeDialog(node, false);
            var result = dlg.showAndWait();
            if (result.isEmpty())
            {
                return;
            }
            ConfigDBView.this.treeViewer.refresh();
        });

        this.cmdDuplicateTree = new MenuItem(
                Messages.ConfigDBView_CmdDuplicateTree);
        this.cmdDuplicateTree.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var oldNode = sel.getSelectedItem().getValue();
            if (null == oldNode.getParent())
            {
                // trying to clone root
                // TODO: error message
                return;
            }
            NodeData newNode;
            try
            {
                newNode = oldNode.clone();
            }
            catch (CloneNotSupportedException e)
            {
                e.printStackTrace();
                return;
            }

            final EditNodeDialog dlg = new EditNodeDialog(newNode, false);
            var result = dlg.showAndWait();
            if (result.isEmpty())
            {
                return;
            }

            /*
             * TODO: still required for the new version? // make sure all CDATA
             * is copied. // TODO: just put the references in the XML and use
             * them. ConfigurationTree.getNodeData(oldNode) .acceptVisitor(new
             * LoadCDataVisitor(), null);
             */
            oldNode.getParent().addChild(result.get());
            ConfigDBView.this.treeViewer.refresh();
        });

        this.cmdCompareTrees = new MenuItem(
                Messages.ConfigDBView_CmdCompareTrees);
        this.cmdCompareTrees.setOnAction((ev) -> {
            final DBCommitInfo ci = LoadedConfiguration.getInstance()
                    .getCurrentCommit();
            DBFileInfo fi;
            if (null == ci)
            { // loaded from XML
                final SelectFileInDBDialog dlg = new SelectFileInDBDialog();
                var result = dlg.showAndWait();
                if (result.isEmpty())
                {
                    return;
                }
                fi = result.get();
            }
            else
            {
                // here, we assume that the user always wants to compare
                // against another revision in the same file when the
                // configuration has been loaded from the database.
                // this could easily be changed when requested.
                fi = ci.getBranch().getFile();
            }
            final SelectRevisionInDBDialog dlg2 = new SelectRevisionInDBDialog(
                    fi);
            var revision = dlg2.showAndWait();
            if (revision.isEmpty())
            {
                return;
            }

            showChanges(revision.get());
        });
        this.cmdCompareTrees.setDisable(true);

        this.cmdShowChanges = new MenuItem(
                Messages.ConfigDBView_CmdShowChanges);
        this.cmdShowChanges.setOnAction((ev) -> {
            showChanges(LoadedConfiguration.getInstance().getCurrentCommit());
        });
        this.cmdShowChanges.setDisable(true);

        this.cmdValidate = new MenuItem(Messages.ConfigDBView_CmdValidate);
        this.cmdValidate.setOnAction((ev) -> {
            runValidation();
        });
        this.cmdValidate.setDisable(true);

        this.cmdEditLeaf = new MenuItem(Messages.ConfigDBView_EditLeaf);
        this.cmdEditLeaf.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.valueTable.getSelectionModel();
            if (sel.isEmpty())
            {
                return;
            }
            final var cv = sel.getSelectedItem();
            if (cv.count() != 1)
            {
                return;
            }
            final String key = cv.all_entries.keySet().iterator().next();
            final LeafData node = cv.all_entries.get(key).get(0);

            final EditLeafDialog dlg = new EditLeafDialog(node, false);
            var newNode = dlg.showAndWait();
            if (newNode.isEmpty())
            {
                return;
            }

            node.getParent().replaceChild(node, newNode.get());
            ConfigDBView.this.valueTable.refresh();
        });
        this.cmdEditLeaf.setDisable(true);

        this.cmdEditGroup = new MenuItem(Messages.ConfigDBView_EditGroup);
        this.cmdEditGroup.setOnAction((ev) -> {
            final var sel = ConfigDBView.this.valueTable.getSelectionModel();
            final EditDialog edit = new EditDialog(sel.getSelectedItem());
            if (edit.showAndWait().isPresent())
            {
                ConfigDBView.this.valueTable.refresh();
            }
        });

        this.cmdHistory = new MenuItem("History...");
        this.cmdHistory.setOnAction((ev) -> {
            try
            {
                final var sel = ConfigDBView.this.valueTable
                        .getSelectionModel();
                if (sel.isEmpty())
                {
                    return;
                }
                final var cv = sel.getSelectedItem();
                if (cv.count() != 1)
                {
                    return;
                }

                final String key = cv.all_entries.keySet().iterator().next();
                final LeafData node = cv.all_entries.get(key).get(0);
                // when the data has been changed, look at the last entry
                // into the DB.
                final Optional<Long> leafId = node.isDirty()
                        ? node.getPredecessor()
                        : node.getId();
                if (!leafId.isPresent())
                {
                    final var alert = new Alert(AlertType.ERROR);
                    alert.setTitle("Error Dialog");
                    alert.setHeaderText("Cannot display history");
                    alert.setContentText("Leaf has not been committed, yet");
                    alert.showAndWait();
                    return;
                }
                try (DBReader dbr = new DBReader())
                {
                    final List<NodeHistoryEntry> history = dbr
                            .getLeafHistory(leafId.get());
                    final HistoryDialog dlg = new HistoryDialog(
                            node.getNodePathAndName(), history);
                    dlg.show();
                }
            }
            catch (final Exception e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        });
        this.cmdHistory.setDisable(true);

        this.cmdInfo = new MenuItem("Commit Information...");
        this.cmdInfo.setOnAction((ev) -> {
            final Alert dialog = new Alert(AlertType.INFORMATION);
            dialog.setHeaderText("Commit Information");
            final StringBuilder message = new StringBuilder();

            final DBCommitInfo commit = LoadedConfiguration.getInstance()
                    .getCurrentCommit();
            message.append(String.format("Commit ID %d\n", commit.getId()));
            message.append(
                    String.format("Comment '%s'\n", commit.getComment()));
            message.append(String.format("File '%s'\n",
                    commit.getBranch().getFile().getFileName()));
            message.append(String.format("Branch '%s'\n",
                    commit.getBranch().getBranchName()));
            message.append(
                    String.format("Committed on %s.\n", commit.getTimestamp()));
            dialog.setContentText(message.toString());
            dialog.showAndWait();
        });
        this.cmdInfo.setDisable(true);

        this.cmdMergeCommit = new MenuItem(Messages.ConfigDBView_MergeCommit);
        this.cmdMergeCommit.setOnAction((ev) -> {
            final Optional<DBCommitInfo> commit = selectCommitId();
            if (!commit.isPresent())
            {
                return;
            }
            NodeData mergeNode = null;
            try (DBReader dbr = new DBReader())
            {
                mergeNode = dbr.read(commit.get());
                if (null == mergeNode)
                {
                    return;
                }
            }
            catch (final Exception e)
            {
                final var alert = new Alert(AlertType.ERROR);
                alert.setTitle("Error Dialog");
                alert.setHeaderText(Messages.ConfigDBView_openDBError);
                alert.setContentText(e.getMessage());
                alert.showAndWait();
                return;
            }

            final var dialog = new MergeView(mergeNode);
            final var result = dialog.showAndWait();
            if (result.isEmpty())
            {
                return;
            }
            CommitMerger.pruneUnselectedBranches(mergeNode, result.get());
            CommitMerger.mergeTrees(LoadedConfiguration.getInstance()
                    .getCurrentTree().rootNode(), mergeNode);
            ConfigDBView.this.treeViewer.refresh();
        });
        this.cmdMergeCommit.setDisable(true);

        this.cmdConvertASICData = new MenuItem("Convert ASIC Data");
        this.cmdConvertASICData.setOnAction((ev) -> {
            new Converter().run();
        });
        this.cmdConvertASICData.setDisable(true);
    }

    /**
     * Building up the main menu
     */
    public void createMenu()
    {
        /* main menu */
        this.fileMenu = new Menu("File");
        this.fileMenu.getItems().add(this.cmdNewFile);
        this.fileMenu.getItems().add(new SeparatorMenuItem());
        this.fileMenu.getItems().add(this.cmdOpenXML);
        this.fileMenu.getItems().add(this.cmdOpenDB);
        this.fileMenu.getItems().add(new SeparatorMenuItem());
        this.fileMenu.getItems().add(this.cmdSaveXML);
        this.fileMenu.getItems().add(this.cmdSaveDB);

        this.commitMenu = new Menu("Commit");
        this.commitMenu.getItems().add(this.cmdShowChanges);
        this.commitMenu.getItems().add(this.cmdCompareTrees);
        this.commitMenu.getItems().add(new SeparatorMenuItem());
        this.commitMenu.getItems().add(this.cmdValidate);
        this.commitMenu.getItems().add(this.cmdInfo);
        this.commitMenu.getItems().add(this.cmdMergeCommit);
        this.commitMenu.getItems().add(this.cmdConvertASICData);

        /* context menu */
        this.treeContextMenuManager = new Menu();
        this.treeContextMenuManager.getItems().add(this.cmdEditNode);
        this.treeContextMenuManager.getItems().add(this.cmdAddLeaf);
        this.treeContextMenuManager.getItems().add(this.cmdAddNode);
        this.treeContextMenuManager.getItems().add(this.cmdDuplicateTree);
        this.treeContextMenuManager.getItems().add(this.cmdDeleteNode);

        this.treeContextMenuManager.setOnShowing((ev) -> {
            // do not show if nothing is selected
            if (ConfigDBView.this.treeViewer.getSelectionModel().isEmpty())
            {
                ConfigDBView.this.cmdAddLeaf.setDisable(true);
                ConfigDBView.this.cmdAddNode.setDisable(true);
                ConfigDBView.this.cmdDeleteNode.setDisable(true);
                ConfigDBView.this.cmdEditNode.setDisable(true);
                ConfigDBView.this.cmdDuplicateTree.setDisable(true);
                return;
            }
            final var sel = ConfigDBView.this.treeViewer.getSelectionModel();
            final var n = sel.getSelectedItem();
            if (null == n.getParent())
            {
                // root selected
                ConfigDBView.this.cmdDeleteNode.setDisable(true);
                ConfigDBView.this.cmdDuplicateTree.setDisable(true);
            }
            else
            {
                ConfigDBView.this.cmdDeleteNode.setDisable(false);
                ConfigDBView.this.cmdDuplicateTree.setDisable(false);
            }
            ConfigDBView.this.cmdAddLeaf.setDisable(false);
            ConfigDBView.this.cmdAddNode.setDisable(false);
            ConfigDBView.this.cmdEditNode.setDisable(false);
        });
        // TODO this.treeViewer.getControl().setMenu(menu);

        /* context menu */
        this.tableContextMenuManager = new Menu();
        this.tableContextMenuManager.getItems().add(this.cmdEditLeaf);
        this.tableContextMenuManager.getItems().add(this.cmdEditGroup);
        this.tableContextMenuManager.getItems().add(this.cmdHistory);

        this.tableContextMenuManager.setOnShowing((ex) -> {
            // do not show if nothing is selected
            if (ConfigDBView.this.treeViewer.getSelectionModel().isEmpty())
            {
                ConfigDBView.this.cmdEditLeaf.setDisable(true);
                ConfigDBView.this.cmdHistory.setDisable(true);
                return;
            }
            final var sel = ConfigDBView.this.valueTable.getSelectionModel();
            final var cv = sel.getSelectedItem();
            ConfigDBView.this.cmdEditLeaf.setDisable(cv.count() != 1);
            ConfigDBView.this.cmdHistory.setDisable(cv.count() != 1);

        });
        // TODO this.valueTable.getControl().setMenu(menu2);
    }

    public void createSelectionChangedListener()
    {
        // this.treeViewer.getSelectionModel().getSelectedItems().addListener(…);
        // TODO
        this.treeViewer.getSelectionModel().selectedItemProperty()
                .addListener((nd) -> {
                    final var item = ConfigDBView.this.treeViewer
                            .getSelectionModel().getSelectedItem();
                    if (null == item)
                    {
                        this.valueTable.setItems(null);
                        return;
                    }
                    final var ctp = new ConfigTableContentProvider();
                    final var data = ctp.getElements(item.getValue());
                    this.valueTable
                            .setItems(FXCollections.observableArrayList(data));
                });
    }

    private void createTableInitialSetup()
    {
        // TODO ColumnViewerToolTipSupport.enableFor(this.valueTable);

        class NameAndDirty
        {
            public String name;
            public boolean dirty;
        }

        var col1 = new TableColumn<CombinedValues, NameAndDirty>(
                Messages.ConfigDBView_ColumnName);
        col1.setMinWidth(100);
        col1.setCellValueFactory((cv) -> {
            final var val = new NameAndDirty();
            val.name = cv.getValue().key;
            val.dirty = cv.getValue().all_entries.values().stream()
                    .anyMatch(l -> l.stream().anyMatch(LeafData::isDirty));
            return new SimpleObjectProperty<NameAndDirty>(val);
        });
        col1.setCellFactory(col -> {
            TableCell<CombinedValues, NameAndDirty> cell = new TableCell<>();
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
        this.valueTable.getColumns().add(col1);

        var col2 = new TableColumn<CombinedValues, String>(
                Messages.ConfigDBView_ColumnNumEntries);
        col2.setMinWidth(50);
        col2.setCellValueFactory((cv) -> {
            var count = cv.getValue().all_entries.values().stream()
                    .collect(Collectors.summarizingInt(List<LeafData>::size))
                    .getSum();
            return new SimpleStringProperty(String.valueOf(count));
        });
        this.valueTable.getColumns().add(col2);

        var col3 = new TableColumn<CombinedValues, String>(
                Messages.ConfigDBView_ColumnType);
        col3.setMinWidth(100);
        col3.setCellValueFactory((cv) -> {
            return new SimpleStringProperty(cv.getValue().getTypesIdentical()
                    ? cv.getValue().value.type()
                    : "<...>"); //$NON-NLS-1$
        });
        this.valueTable.getColumns().add(col3);

        var col4 = new TableColumn<CombinedValues, String>(
                Messages.ConfigDBView_ColumnValue);
        col4.setMinWidth(100);
        col4.setCellValueFactory((cv) -> {
            return new SimpleStringProperty(cv.getValue().getValuesIdentical()
                    ? cv.getValue().value.toString()
                    : "<...>"); //$NON-NLS-1$
        });
        col4.setStyle("-fx-alignment: CENTER-RIGHT;");
        this.valueTable.getColumns().add(col4);

        var col5 = new TableColumn<CombinedValues, String>(
                Messages.ConfigDBView_ColumnUnit);
        col5.setMinWidth(50);
        col5.setCellValueFactory((cv) -> {
            return new SimpleStringProperty(
                    cv.getValue().getUnitsIdentical() ? cv.getValue().unit
                            : "<...>"); //$NON-NLS-1$
        });
        this.valueTable.getColumns().add(col5);

        this.valueTable
                .setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        this.valueTable.setOnMouseClicked((ev) -> {
            if ((ev.getButton() != MouseButton.PRIMARY)
                    || (ev.getClickCount() != 2)
                    || (ev.getEventType() != MouseEvent.MOUSE_CLICKED))
            {
                return;
            }
            final var item = this.valueTable.getSelectionModel()
                    .getSelectedItem();
            if (null == item)
            {
                return;
            }

            final var dlg = new EditDialog(item);
            dlg.showAndWait();
            // (CombinedValues) sel.getFirstElement());
            // edit.create();
            // if (edit.open() == Window.OK)
            // {
            // ConfigDBView.this.valueTable.refresh();
        });
        // final TableViewerColumn col1 = new TableViewerColumn(this.valueTable,
        // SWT.LEFT);
        // col1.setLabelProvider(new ColumnLabelProvider()
        // {
        // @Override
        // public Font getFont(Object element)
        // {
        // if (!((CombinedValues) element).isAtTopLevel())
        // {
        // return null;
        // }
        // return JFaceResources.getFontRegistry()
        // .getBold(JFaceResources.DEFAULT_FONT);
        // }
        //
        // @Override
        // public String getToolTipText(Object element)
        // {
        // return ((CombinedValues) element).pvNames;
        // }
        // });

        // final TableViewerColumn col3 = new TableViewerColumn(this.valueTable,
        // SWT.LEFT);
        // col3.getColumn().setText(Messages.ConfigDBView_ColumnType);
        // col3.getColumn().setWidth(100);
        // col3.setLabelProvider(new ColumnLabelProvider()
        // {
        // @Override
        // public Font getFont(Object element)
        // {
        // if (((CombinedValues) element).getTypesIdentical())
        // {
        // return null;
        // }
        // return JFaceResources.getFontRegistry()
        // .getItalic(JFaceResources.DEFAULT_FONT);
        // }
        //
        // @Override
        // public Color getForeground(Object element)
        // {
        // return ((CombinedValues) element).getTypesIdentical() ? null
        // : ColorConstants.gray;
        // }
        // });

        // final TableViewerColumn col4 = new TableViewerColumn(this.valueTable,
        // SWT.LEFT);
        // col4.getColumn().setText(Messages.ConfigDBView_ColumnValue);
        // col4.getColumn().setWidth(100);
        // col4.setLabelProvider(new ColumnLabelProvider()
        // {
        // @Override
        // public Font getFont(Object element)
        // {
        // if (((CombinedValues) element).getValuesIdentical())
        // {
        // return null;
        // }
        // return JFaceResources.getFontRegistry()
        // .getItalic(JFaceResources.DEFAULT_FONT);
        // }
        //
        // @Override
        // public Color getForeground(Object element)
        // {
        // return ((CombinedValues) element).getValuesIdentical() ? null
        // : ColorConstants.gray;
        // }
        // });

        // final TableViewerColumn col5 = new TableViewerColumn(this.valueTable,
        // SWT.LEFT);
        // col5.getColumn().setText(Messages.ConfigDBView_ColumnUnit);
        // col5.getColumn().setWidth(50);
        // col5.setLabelProvider(new ColumnLabelProvider()
        // {
        // @Override
        // public Font getFont(Object element)
        // {
        // if (((CombinedValues) element).getUnitsIdentical())
        // {
        // return null;
        // }
        // return JFaceResources.getFontRegistry()
        // .getItalic(JFaceResources.DEFAULT_FONT);
        // }
        //
        // @Override
        // public Color getForeground(Object element)
        // {
        // return ((CombinedValues) element).getUnitsIdentical() ? null
        // : ColorConstants.gray;
        // }
        // });

        // this.valueTable.addDoubleClickListener(new IDoubleClickListener()
        // {
        // @Override
        // public void doubleClick(DoubleClickEvent event)
        // {
        // final IStructuredSelection sel = (IStructuredSelection) event
        // .getSelection();
        // final EditDialog edit = new EditDialog(parent.getShell(),
        // (CombinedValues) sel.getFirstElement());
        // edit.create();
        // if (edit.open() == Window.OK)
        // {
        // ConfigDBView.this.valueTable.refresh();
        // }
        // }
        // });
    }

    private Node createGroupLabel(final Pair<NodeData, Integer> newValue)
    {
        final var hbox = new HBox();
        final var contribution = new Text(
                newValue.getKey().getPVNameContribution());
        contribution.setFill(Color.web("AA0000"));
        final var name = new Text(newValue.getKey().getName());

        hbox.getChildren().add(contribution);
        HBox.setMargin(contribution, new Insets(0, 0, 0, newValue.getValue()));
        hbox.setSpacing(2.0);
        hbox.getChildren().add(name);
        return hbox;
    }

    private void createTreeInitialSetup()
    {
        final var col1 = new TreeTableColumn<NodeData, Pair<NodeData, Integer>>(
                Messages.ConfigDBView_ColumnName);
        col1.setMinWidth(250);
        col1.setCellValueFactory((val) -> {
            final var level = ConfigDBView.this.treeViewer
                    .getTreeItemLevel(val.getValue());
            final var nd = val.getValue().getValue();
            // TODO: these values shouldn't be hardcoded.
            // it's the "-fx-indent" style property and the disclosure button
            // width
            return new SimpleObjectProperty<>(
                    new Pair<NodeData, Integer>(nd, 14 * level + 10));
        });
        col1.setCellFactory(col -> {
            TreeTableCell<NodeData, Pair<NodeData, Integer>> cell = new TreeTableCell<>();
            cell.itemProperty().addListener((observableValue, o, newValue) -> {
                if (newValue != null)
                {
                    // final var skin =
                    // (TreeTableViewSkin<?>)ConfigDBView.this.treeViewer.getSkin();
                    cell.setGraphic(createGroupLabel(newValue));

                    if (newValue.getKey().isDirty())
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
                    cell.setGraphic(null);
                    cell.setStyle("-fx-font-style: normal"); //$NON-NLS-1$
                }
            });
            return cell;
        });

        this.treeViewer.getColumns().add(col1);

        final var col2 = new TreeTableColumn<NodeData, String>(
                Messages.ConfigDBView_ColumnAttributes);
        col2.setMinWidth(150);
        col2.setCellValueFactory((val) -> {
            return new SimpleStringProperty(
                    val.getValue().getValue().getAttributeString());
        });
        this.treeViewer.getColumns().add(col2);

        this.treeViewer
                .setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY);
    }

    /**
     * Runs any pre-save verification on the data.
     *
     * @return true, if the save can go ahead, false if not.
     */
    public boolean preSaveHook()
    {
        if (!runValidation())
        {
            return false;
        }
        return true;
    }

    public boolean runValidation()
    {
        // final Validator v = new Validator();
        // return v.runAll(LoadedConfiguration.getInstance().getCurrentTree());
        return true;
    }

    private void setTreeRoot(NodeData nd)
    {
        final var oldRoot = this.treeViewer.getRoot();
        if (null != oldRoot)
        {
            oldRoot.getValue().removeListener(this.rootChangeListener);
        }
        if (null != nd)
        {
            this.treeViewer.setRoot(new TreeNodeData(nd));
            nd.addListener(this.rootChangeListener);
            System.out.println("listener on: " + nd);
        }
        else
        {
            this.treeViewer.setRoot(null);
        }
    }

    protected void showChanges(DBCommitInfo dbCommitInfo)
    {
        try (final DBReader dbr = new DBReader())
        {
            final NodeData doc = dbr.read(dbCommitInfo);
            if (null == doc)
            {
                return;
            }
            final ConfigurationTree tree2 = new ConfigurationTree(doc);

            final DiffDialog dlg = new DiffDialog(
                    LoadedConfiguration.getInstance().getCurrentTree(), tree2);
            dlg.showAndWait();
        }
        catch (final Exception e)
        {
            final var alert = new Alert(AlertType.ERROR);
            alert.setTitle("Error Dialog");
            alert.setHeaderText(Messages.ConfigDBView_openDBError);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @Override
    public AppDescriptor getAppDescriptor()
    {
        return app;
    }
}
