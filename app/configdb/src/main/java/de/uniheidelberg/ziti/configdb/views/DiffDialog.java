package de.uniheidelberg.ziti.configdb.views;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LeafVisitor;
import javafx.scene.control.Dialog;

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

    private TableViewer tableViewer;

    public DiffDialog(final ConfigurationTree tree1,
            final ConfigurationTree tree2)
    {
        super(parentShell);
        this.tree1 = tree1;
        this.tree2 = tree2;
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

        this.tableViewer.setInput(this.differences);
    }

    @Override
    public void create()
    {
        super.create();
        setTitle("Difference");
        compare();
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        final Composite area = (Composite) super.createDialogArea(parent);
        area.setLayout(new GridLayout());

        final Table table = new Table(area,
                SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL);
        this.tableViewer = new TableViewer(table);
        ColumnViewerToolTipSupport.enableFor(this.tableViewer);
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        area.pack();

        final TableViewerColumn col1 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col1.getColumn().setText("PV name");
        col1.getColumn().setWidth(150);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((Difference) element).pvName;
            }
        });

        final TableViewerColumn col2 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col2.getColumn().setText("Current Value");
        col2.getColumn().setWidth(100);
        col2.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                final LeafData ld = ((Difference) element).leaf1;
                return (null == ld) ? "deleted" : ld.toString();
            }

        });

        final TableViewerColumn col3 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col3.getColumn().setText("Old Value");
        col3.getColumn().setWidth(100);
        col3.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                final LeafData ld = ((Difference) element).leaf2;
                return (null == ld) ? "deleted" : ld.toString();
            }

        });

        this.tableViewer.setContentProvider(new IStructuredContentProvider()
        {

            @Override
            public void dispose()
            {
                // nothing to do, here

            }

            @Override
            public Object[] getElements(Object inputElement)
            {
                @SuppressWarnings("unchecked")
                final List<Difference> data = (List<Difference>) inputElement;
                return data.toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here

            }
        });

        return area;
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
