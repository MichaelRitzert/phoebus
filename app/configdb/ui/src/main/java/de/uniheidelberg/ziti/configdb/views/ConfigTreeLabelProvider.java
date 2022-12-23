package de.uniheidelberg.ziti.configdb.views;

import de.uniheidelberg.ziti.configdb.models.NodeData;
import javafx.util.Callback;

/**
 * A label provider that respects the dirty state and pvprefix attribute of a
 * Node.
 * 
 * It is expected that the elements are instance of NodeData.
 * 
 * @author Michael Ritzert
 */
public class ConfigTreeLabelProvider implements Callback<NodeData, String>
{
    @Override
    public String call(NodeData nd)
    {

        final String pvprefix = nd.getPVNameContribution() + nd.getName();
        final String styledString = pvprefix;
        return styledString;
    }

}
