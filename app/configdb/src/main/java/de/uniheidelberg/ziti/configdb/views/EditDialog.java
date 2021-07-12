package de.uniheidelberg.ziti.configdb.views;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.CombinedValues;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;
import javafx.scene.control.Dialog;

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
    TableViewer valueTable;
    Action deleteLeafAction;
    Action editLeafAction;
    Action historyAction;
    Action loadCDataAction;
    Action saveCDataAction;

    public EditDialog(CombinedValues oldValue)
    {
        super();
        this.oldValues = oldValue;

        this.historyAction = new Action("History...")
        {
            @Override
            public void run()
            {
                try
                {
                    final IStructuredSelection sel = (IStructuredSelection) EditDialog.this.valueTable
                            .getSelection();
                    if (sel.isEmpty())
                    {
                        return;
                    }
                    final Entry e = (Entry) sel.getFirstElement();
                    // when the data has been changed, look at the last entry
                    // into the DB.
                    final Optional<Long> leafId = e.leaf.isDirty()
                            ? e.leaf.getPredecessor() : e.leaf.getId();
                    if (!leafId.isPresent())
                    {
                        MessageDialog.openError(getShell(),
                                "Cannot display history",
                                "Leaf has not been committed, yet.");
                        return;
                    }
                    try (DBReader dbr = new DBReader())
                    {
                        final List<NodeHistoryEntry> history = dbr
                                .getLeafHistory(leafId.get());
                        final HistoryDialog dlg = new HistoryDialog(getShell(),
                                e.leaf.getNodePathAndName(), history);
                        dlg.open();
                    }
                }
                catch (final Exception e)
                {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        };
        this.historyAction.setEnabled(false);

        this.loadCDataAction = new Action("Load CDATA...")
        {
            @Override
            public void run()
            {
                final FileDialog fd = new FileDialog(getShell());
                fd.setText("Select CDATA content");
                /*
                 * fd.setFilterExtensions(new String[] { "*.xml" });
                 * //$NON-NLS-1$ fd.setFilterNames(new String[] {
                 * Messages.ConfigDBView_XMLfiles });
                 */
                final String pathToFile = fd.open();
                if (null == pathToFile)
                {
                    return;
                }

                final IStructuredSelection sel = (IStructuredSelection) EditDialog.this.valueTable
                        .getSelection();
                if (sel.isEmpty())
                {
                    return;
                }
                final Entry e = (Entry) sel.getFirstElement();
                final Path path = Paths.get(pathToFile);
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

            }
        };

        this.saveCDataAction = new Action("Save CDATA...")
        {
            @Override
            public void run()
            {
                final FileDialog fd = new FileDialog(getShell(), SWT.SAVE);
                fd.setText("Select CDATA output file");
                final String pathToFile = fd.open();
                if (null == pathToFile)
                {
                    return;
                }
                final IStructuredSelection sel = (IStructuredSelection) EditDialog.this.valueTable
                        .getSelection();
                if (sel.isEmpty())
                {
                    return;
                }
                final Entry e = (Entry) sel.getFirstElement();
                if (!(e.leaf instanceof CDataLeafData))
                {
                    return;
                }
                final CDataLeafData leaf = (CDataLeafData) e.leaf;
                final Path path = Paths.get(pathToFile);
                try
                {
                    Files.write(path, leaf.get());
                }
                catch (final Exception e1)
                {
                    // TODO Auto-generated catch block
                    e1.printStackTrace();
                }
            }
        };

        this.editLeafAction = new Action("Edit...")
        {
            @Override
            public void run()
            {
                final IStructuredSelection sel = (IStructuredSelection) EditDialog.this.valueTable
                        .getSelection();
                if (sel.isEmpty())
                {
                    return;
                }
                final Entry e = (Entry) sel.getFirstElement();

                final EditLeafDialog dlg = new EditLeafDialog(getShell(),
                        e.leaf, false);
                if (dlg.open() != Window.OK)
                {
                    return;
                }

                final LeafData newNode = dlg.getNewNode();
                e.leaf.getParent().replaceChild(e.leaf, newNode);
                EditDialog.this.oldValues.replaceNode(e.leaf, newNode);
                e.leaf = newNode;
                EditDialog.this.valueTable.refresh(e);
            }
        };
        this.editLeafAction.setEnabled(false);

        this.deleteLeafAction = new Action("Delete")
        {
            @Override
            public void run()
            {
                final IStructuredSelection sel = (IStructuredSelection) EditDialog.this.valueTable
                        .getSelection();
                if (sel.isEmpty())
                {
                    return;
                }
                final Entry e = (Entry) sel.getFirstElement();
                final LeafData nd = e.leaf;
                final NodeData parent = nd.getParent();
                parent.removeChild(nd);
                EditDialog.this.oldValues.removeNode(nd);
                EditDialog.this.valueTable.refresh();
            }
        };
        this.deleteLeafAction.setEnabled(false);
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.EditDialog_Title);
        setMessage(String.format(Messages.EditDialog_Message,
                this.oldValues.key, this.oldValues.root.getNodePathAndName()));
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        final Composite area = (Composite) super.createDialogArea(parent);
        area.setLayout(new GridLayout());

        final Table table = new Table(area,
                SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL);
        this.valueTable = new TableViewer(table);
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        area.pack();

        final TableViewerColumn col1 = new TableViewerColumn(this.valueTable,
                SWT.LEFT);
        col1.getColumn().setText(Messages.ConfigDBView_ColumnName);
        col1.getColumn().setWidth(400);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public Font getFont(Object element)
            {
                if (!((Entry) element).leaf.isDirty())
                {
                    return null;
                }
                return JFaceResources.getFontRegistry()
                        .getItalic(JFaceResources.DEFAULT_FONT);
            }

            @Override
            public String getText(Object element)
            {
                return ((Entry) element).text;
            }

        });

        final TableViewerColumn col2 = new TableViewerColumn(this.valueTable,
                SWT.LEFT);
        col2.getColumn().setText(Messages.ConfigDBView_ColumnType);
        col2.getColumn().setWidth(80);
        col2.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((Entry) element).leaf.type();
            }

        });

        final TableViewerColumn col3 = new TableViewerColumn(this.valueTable,
                SWT.LEFT);
        col3.getColumn().setText(Messages.ConfigDBView_ColumnValue);
        col3.getColumn().setWidth(100);
        col3.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((Entry) element).leaf.toString();
            }

        });
        col3.setEditingSupport(new LeafEditingSupport(this.valueTable));

        final TableViewerColumn col4 = new TableViewerColumn(this.valueTable,
                SWT.LEFT);
        col4.getColumn().setText(Messages.ConfigDBView_ColumnUnit);
        col4.getColumn().setWidth(50);
        col4.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((Entry) element).leaf.getUnit();
            }

        });

        this.valueTable.setContentProvider(new IStructuredContentProvider()
        {

            @Override
            public void dispose()
            {
                // nothing to do, here

            }

            @Override
            public Object[] getElements(Object inputElement)
            {
                final CombinedValues cv = (CombinedValues) inputElement;
                final List<Object> ret = new ArrayList<>();
                final String rootpath = cv.root.getNodePathAndName();
                for (final Map.Entry<String, List<LeafData>> e : cv.all_entries
                        .entrySet())
                {
                    for (final LeafData leaf : e.getValue())
                    {
                        final String path = leaf.getNodePathAndName();
                        ret.add(new Entry(
                                "..." + path.substring(rootpath.length()), //$NON-NLS-1$
                                leaf));
                    }
                }
                return ret.toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here

            }
        });

        this.valueTable.setInput(this.oldValues);

        final MenuManager menuManager = new MenuManager();
        menuManager.addMenuListener((IMenuManager manager) -> {
            // do not show if nothing is selected
            final IStructuredSelection sel = (IStructuredSelection) this.valueTable
                    .getSelection();
            if (sel.isEmpty())
            {
                this.historyAction.setEnabled(false);
                this.editLeafAction.setEnabled(false);
                this.deleteLeafAction.setEnabled(false);
            }
            else
            {
                this.historyAction.setEnabled(true);
                this.editLeafAction.setEnabled(true);
                this.deleteLeafAction.setEnabled(true);
            }

            if (!sel.isEmpty() && ((Entry) sel
                    .getFirstElement()).leaf instanceof CDataLeafData)
            {
                this.loadCDataAction.setEnabled(true);
                this.saveCDataAction.setEnabled(true);
            }
            else
            {
                this.loadCDataAction.setEnabled(false);
                this.saveCDataAction.setEnabled(false);
            }
        });
        menuManager.add(this.editLeafAction);
        menuManager.add(this.deleteLeafAction);
        menuManager.add(this.historyAction);
        menuManager.add(new Separator());
        menuManager.add(this.loadCDataAction);
        menuManager.add(this.saveCDataAction);
        final Menu menu = menuManager
                .createContextMenu(this.valueTable.getControl());
        this.valueTable.getControl().setMenu(menu);

        return area;
    }

    @Override
    protected void okPressed()
    {
        // newValue = txtNewValue.getText();
        super.okPressed();
    }
}
