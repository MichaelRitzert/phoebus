package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TextCellEditor;

public class AttributeValueEditingSupport extends EditingSupport
{
    private final TableViewer viewer;
    private final CellEditor editor;

    public AttributeValueEditingSupport(TableViewer viewer)
    {
        super(viewer);
        this.viewer = viewer;
        this.editor = new TextCellEditor(viewer.getTable());
    }

    @Override
    protected boolean canEdit(Object element)
    {
        return true;
    }

    @Override
    protected CellEditor getCellEditor(Object element)
    {
        return this.editor;
    }

    @Override
    protected Object getValue(Object element)
    {
        return ((AttributeTableContentProvider.Entry) element).value;
    }

    @Override
    protected void setValue(Object element, Object value)
    {
        final AttributeTableContentProvider.Entry n = (AttributeTableContentProvider.Entry) element;
        n.value = String.valueOf(value);
        AttributeEditor editor = (AttributeEditor)this.viewer.getTable().getParent();
        editor.updateAttribute(n.name, n.value);
    }

}
