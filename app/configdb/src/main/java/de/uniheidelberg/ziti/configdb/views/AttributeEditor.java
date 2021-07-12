package de.uniheidelberg.ziti.configdb.views;

import java.util.Map;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;

public class AttributeEditor extends Composite
{
    private Button bAdd;
    Button bDel;
    Button bEdit;
    private TableViewer attrTable;
    private final Map<String, String> attributes;

    public AttributeEditor(Composite parent, Map<String, String> data)
    {
        super(parent, SWT.NONE);
        // operate directly on the data
        this.attributes = data;
        createWidgets();
    }

    protected void addAttribute()
    {
        final EditAttributeDialog dlg = new EditAttributeDialog(getShell());
        if (dlg.open() == Window.OK)
        {
            this.attributes.put(dlg.getAttributeName(),
                    dlg.getAttributeValue());
            this.attrTable.refresh();
        }
    }

    @Override
    protected void checkSubclass()
    {
        // this is mean...
    }

    private void createAttributeTable()
    {
        final Table table = this.attrTable.getTable();
        table.setHeaderVisible(true);
        table.setLinesVisible(true);

        final TableViewerColumn col1 = new TableViewerColumn(this.attrTable,
                SWT.LEFT);
        col1.getColumn().setText("Name");
        col1.getColumn().setWidth(100);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((AttributeTableContentProvider.Entry) element).name;
            }
        });
        col1.setEditingSupport(new AttributeNameEditingSupport(this.attrTable));

        final TableViewerColumn col2 = new TableViewerColumn(this.attrTable,
                SWT.LEFT);
        col2.getColumn().setText("Value");
        col2.getColumn().setWidth(100);
        col2.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((AttributeTableContentProvider.Entry) element).value;
            }
        });
        col2.setEditingSupport(
                new AttributeValueEditingSupport(this.attrTable));
    }

    private void createWidgets()
    {
        this.setLayoutData(new GridData(
                GridData.FILL_VERTICAL | GridData.FILL_HORIZONTAL));
        final GridLayout layout = new GridLayout();
        layout.numColumns = 4;
        this.setLayout(layout);

        final Label lAttr = new Label(this, SWT.LEFT);
        lAttr.setText("Attributes");
        lAttr.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        this.bAdd = new Button(this, SWT.PUSH);
        this.bAdd.setText("Add");
        this.bAdd.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                addAttribute();
            }
        });
        this.bEdit = new Button(this, SWT.PUSH);
        this.bEdit.setText("Edit");
        this.bEdit.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                editAttribute();
            }
        });
        this.bEdit.setEnabled(false);

        this.bDel = new Button(this, SWT.PUSH);
        this.bDel.setText("Delete");
        this.bDel.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                delAttribute();
            }
        });
        // no attribute selected => start disabled
        this.bDel.setEnabled(false);

        final GridData gd = new GridData();
        gd.horizontalAlignment = GridData.FILL;
        gd.verticalAlignment = GridData.FILL;
        gd.horizontalSpan = 4;
        this.attrTable = new TableViewer(this);
        this.attrTable.getTable().setLayoutData(gd);
        createAttributeTable();
        this.attrTable.setContentProvider(new AttributeTableContentProvider());
        this.attrTable.setInput(this.attributes);
        this.attrTable
                .addSelectionChangedListener((SelectionChangedEvent event) -> {
                    this.bDel.setEnabled(!event.getSelection().isEmpty());
                    this.bEdit.setEnabled(!event.getSelection().isEmpty());
                });

    }

    protected void delAttribute()
    {
        final IStructuredSelection sel = (IStructuredSelection) this.attrTable
                .getSelection();
        if (sel.isEmpty())
        {
            // shouldn't happen, but play it safe
            return;
        }
        final AttributeTableContentProvider.Entry e = (AttributeTableContentProvider.Entry) sel
                .getFirstElement();
        this.attributes.remove(e.name);
        this.attrTable.refresh();
    }

    protected void editAttribute()
    {
        final IStructuredSelection sel = (IStructuredSelection) this.attrTable
                .getSelection();
        if (sel.isEmpty())
        {
            // shouldn't happen, but play it safe
            return;
        }
        final AttributeTableContentProvider.Entry n = (AttributeTableContentProvider.Entry) sel
                .getFirstElement();
        final EditAttributeDialog dlg = new EditAttributeDialog(getShell(),
                n.name, n.value);
        if (dlg.open() == Window.OK)
        {
            this.attributes.remove(n.name);
            this.attributes.put(dlg.getAttributeName(),
                    dlg.getAttributeValue());
            this.attrTable.refresh();
        }
    }

    void renameAttribute(final String from, final String to)
    {
        final String value = this.attributes.remove(from);
        this.attributes.put(to, value);
        this.attrTable.refresh();
    }

    void updateAttribute(final String name, final String newValue)
    {
        this.attributes.put(name, newValue);
        this.attrTable.refresh();
    }
}
