package de.uniheidelberg.ziti.configdb.views;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LeafVisitor;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// TODO: add menu entry for history view

/** Leaves with identical PV names are compared. */
public class DiffDialog extends Dialog<Boolean> implements LeafVisitor
{
    /**
     * A difference in the data.
     *
     * Either one of the leaf nodes may be null, meaning a deleted/new node.
     *
     * @author ritzert
     *
     */
    protected class Difference
    {
        String pvName;
        LeafData leaf1;
        LeafData leaf2;

        public Difference(final String pvName, final LeafData l1,
                final LeafData l2)
        {
            this.pvName = pvName;
            this.leaf1 = l1;
            this.leaf2 = l2;
        }
    }

    private final ConfigurationTree tree1;
    private final ConfigurationTree tree2;

    private LinkedList<Difference> differences;

    private TableView<Difference> tableView;

    public DiffDialog(final ConfigurationTree tree1,
            final ConfigurationTree tree2)
    {
        super();
        this.tree1 = tree1;
        this.tree2 = tree2;

        setTitle("Difference");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK);

        this.tableView = new TableView<>();

        // ColumnViewerToolTipSupport.enableFor(this.tableViewer);
        // table.setHeaderVisible(true);
        // table.setLinesVisible(true);

        final var col1 = new TableColumn<Difference, String>("PV name");
        col1.setMinWidth(150);
        col1.setCellValueFactory(
                cv -> new SimpleStringProperty(cv.getValue().pvName));
        this.tableView.getColumns().add(col1);

        final var col2 = new TableColumn<Difference, String>("Current Value");
        col2.setMinWidth(100);
        col2.setCellValueFactory(cv -> {
            final LeafData ld = cv.getValue().leaf1;
            return new SimpleStringProperty(
                    (null == ld) ? "deleted" : ld.toString());
        });
        this.tableView.getColumns().add(col2);

        final var col3 = new TableColumn<Difference, String>("Old Value");
        col3.setMinWidth(100);
        col3.setCellValueFactory(cv -> {
            final LeafData ld = cv.getValue().leaf2;
            return new SimpleStringProperty(
                    (null == ld) ? "deleted" : ld.toString());
        });
        this.tableView.getColumns().add(col3);

        getDialogPane().setContent(this.tableView);

        compare();
    }

    protected void compare()
    {
        final Map<String, LeafData> pvs1 = iteratePVs(this.tree1);
        final Map<String, LeafData> pvs2 = iteratePVs(this.tree2);

        this.differences = new LinkedList<>();
        for (final Map.Entry<String, LeafData> entry : pvs1.entrySet())
        {
            final LeafData leaf1 = entry.getValue();
            if (!pvs2.containsKey(entry.getKey()))
            {
                this.differences
                        .addLast(new Difference(entry.getKey(), leaf1, null));
                continue;
            }
            final LeafData leaf2 = pvs2.remove(entry.getKey());
            if (!leaf1.compareValues(leaf2))
            {
                this.differences
                        .addLast(new Difference(entry.getKey(), leaf1, leaf2));
                continue;
            }
        }
        for (final Map.Entry<String, LeafData> entry : pvs2.entrySet())
        {
            this.differences.addLast(
                    new Difference(entry.getKey(), null, entry.getValue()));
        }

        this.tableView
                .setItems(FXCollections.observableArrayList(this.differences));
    }

    protected Map<String, LeafData> iteratePVs(final ConfigurationTree tree)
    {
        final Map<String, LeafData> pvs = new HashMap<>();
        tree.rootNode().acceptVisitor(this, pvs);
        return pvs;
    }

    @Override
    public boolean visit(LeafData d, Object userData)
    {
        @SuppressWarnings("unchecked")
        final Map<String, LeafData> pvs = (Map<String, LeafData>) userData;
        final String pvName = d.getPVName();
        pvs.put(pvName, d);
        return true;
    }
}
