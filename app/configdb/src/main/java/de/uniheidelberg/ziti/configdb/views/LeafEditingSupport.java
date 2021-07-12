package de.uniheidelberg.ziti.configdb.views;

import java.text.DecimalFormat;
import java.text.ParseException;

import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TextCellEditor;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LimitException;
import de.uniheidelberg.ziti.configdb.models.StringLeafData;

public class LeafEditingSupport extends EditingSupport
{
    private final CellEditor editor;

    public LeafEditingSupport(TableViewer viewer)
    {
        super(viewer);
        this.editor = new TextCellEditor(viewer.getTable());
    }

    @Override
    protected boolean canEdit(Object element)
    {
        return !(((EditDialog.Entry) element).leaf instanceof CDataLeafData);
    }

    @Override
    protected CellEditor getCellEditor(Object element)
    {
        return this.editor;
    }

    @Override
    protected Object getValue(Object element)
    {
        final LeafData ld = ((EditDialog.Entry) element).leaf;
        return ld.toString();
    }

    @Override
    protected void setValue(Object element, Object value)
    {
        if (!(value instanceof String))
        {
            // String.
            return;
        }
        final String text = (String) value;
        final LeafData ld = ((EditDialog.Entry) element).leaf;
        if (ld instanceof StringLeafData)
        {
            ((StringLeafData) ld).setValue(text);
        }
        else if (ld instanceof IntegerLeafData)
        {
            try
            {
                ((IntegerLeafData) ld).setValue(Integer.parseInt(text));
            }
            catch (final NumberFormatException e)
            {
                return;
            }
            catch (final LimitException e)
            {
                MessageDialog.openError(null,
                        Messages.LeafEditingSupport_BadValue, e.getMessage());
                return;
            }
        }
        else if (ld instanceof DoubleLeafData)
        {
            try
            {
                ((DoubleLeafData) ld).setValue(new DecimalFormat()
                        .parse(text.replace('e', 'E')).doubleValue());
            }
            catch (final ParseException e)
            {
                return;
            }
            catch (final LimitException e)
            {
                MessageDialog.openError(null,
                        Messages.LeafEditingSupport_BadValue, e.getMessage());
                return;
            }
        }
        getViewer().update(element, null);
    }
}
