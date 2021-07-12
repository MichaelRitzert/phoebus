package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.swt.graphics.Image;

import de.uniheidelberg.ziti.configdb.models.NodeData;

public class ConfigTreeAttributeLabelProvider implements IStyledLabelProvider
{
    @Override
    public void addListener(ILabelProviderListener listener)
    {
    }

    @Override
    public void dispose()
    {
    }

    @Override
    public Image getImage(Object element)
    {
        return null;
    }

    @Override
    public StyledString getStyledText(Object element)
    {
        if (!(element instanceof NodeData))
        {
            throw new IllegalArgumentException(
                    "Expected NodeData, got " + element.getClass().getName());
        }
        final NodeData n = (NodeData) element;
        final String attributes = n.getAttributeString();
        return new StyledString(attributes);
    }

    @Override
    public boolean isLabelProperty(Object element, String property)
    {
        return false;
    }

    @Override
    public void removeListener(ILabelProviderListener listener)
    {
    }

}
