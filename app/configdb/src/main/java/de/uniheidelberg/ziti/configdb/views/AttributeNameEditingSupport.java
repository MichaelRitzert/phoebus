package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TextCellEditor;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;

public class AttributeNameEditingSupport extends EditingSupport
{
    private final TableViewer viewer;
    private final CellEditor editor;

    public AttributeNameEditingSupport(TableViewer viewer)
    {
        super(viewer);
        this.viewer = viewer;
        this.editor = new TextCellEditor(viewer.getTable());
        this.editor.setValidator((value) -> {
            final String s = String.valueOf(value);
            if (!ConfigurationTree.isValidXMLName(s))
            {
                return "Not a valid XML name.";
            }
            return null;
        });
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
        return ((AttributeTableContentProvider.Entry) element).name;
    }

    @Override
    protected void setValue(Object element, Object value)
    {
        final AttributeTableContentProvider.Entry n = (AttributeTableContentProvider.Entry) element;
        final String oldname = n.name;
        n.name = String.valueOf(value);
        AttributeEditor editor = (AttributeEditor) this.viewer.getTable()
                .getParent();
        editor.renameAttribute(oldname, n.name);
    }

}
