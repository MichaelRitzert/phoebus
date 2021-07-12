package de.uniheidelberg.ziti.configdb.views;

import java.util.List;

import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;
import javafx.scene.control.Alert;
import javafx.scene.control.TableView;

public class HistoryDialog extends Alert
{
    private final List<NodeHistoryEntry> data;
    private TableView tableViewer;
    private final String leafName;

    public HistoryDialog(String leafName,
            List<NodeHistoryEntry> data)
    {
        super(AlertType.INFORMATION);
        this.data = data;
        this.leafName = leafName;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle("Leaf History");
        setMessage(
                String.format("Commit history for leaf '%s'.", this.leafName));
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
        col1.getColumn().setText("Date");
        col1.getColumn().setWidth(150);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((NodeHistoryEntry) element).commitTime.toString();
            }

            @Override
            public String getToolTipText(Object element)
            {
                final NodeHistoryEntry e = (NodeHistoryEntry) element;
                return String.format("On branch '%s' in file '%s'.",
                        e.branchName, e.fileName);

            }

        });

        final TableViewerColumn col2 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col2.getColumn().setText("User");
        col2.getColumn().setWidth(100);
        col2.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((NodeHistoryEntry) element).commitUser;
            }

        });

        final TableViewerColumn col3 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col3.getColumn().setText("Value");
        col3.getColumn().setWidth(100);
        col3.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((NodeHistoryEntry) element).value();
            }

        });

        final TableViewerColumn col4 = new TableViewerColumn(this.tableViewer,
                SWT.LEFT);
        col4.getColumn().setText("Comment");
        col4.getColumn().setWidth(200);
        col4.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((NodeHistoryEntry) element).commitComment;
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
                final List<NodeHistoryEntry> elements = (List<NodeHistoryEntry>) inputElement;
                return elements.toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here

            }
        });

        this.tableViewer.setInput(this.data);
        return area;
    }
}
