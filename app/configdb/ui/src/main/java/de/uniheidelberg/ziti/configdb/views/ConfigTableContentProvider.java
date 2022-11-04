package de.uniheidelberg.ziti.configdb.views;

import java.util.SortedMap;
import java.util.TreeMap;

import de.uniheidelberg.ziti.configdb.models.CombinedValues;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;

public class ConfigTableContentProvider
{
    private SortedMap<String, CombinedValues> cv;

    private void fillCV(final NodeData root, final NodeData parent,
            final String location)
    {
        for (NodeData n : parent)
        {
            if (n.isLeaf())
            {
                final LeafData data = (LeafData) n;
                final CombinedValues other = this.cv.get(n.getName());
                if (other != null)
                {
                    other.addEntry(location, data);
                }
                else
                {
                    final CombinedValues c = new CombinedValues(root,
                            n.getName(), location, data);
                    this.cv.put(n.getName(), c);
                }
            }
            else
            {
                final StringBuilder newLocation = new StringBuilder();
                if (!location.isEmpty())
                {
                    newLocation.append(location);
                    newLocation.append("/"); //$NON-NLS-1$
                }
                newLocation.append(n.getFullNodeName());
                fillCV(root, n, newLocation.toString());
            }
        }
    }

    public CombinedValues[] getElements(NodeData inputElement)
    {
        if (!(inputElement instanceof NodeData))
        {
            return null;
        }
        final NodeData n = (NodeData) inputElement;

        this.cv = new TreeMap<>();
        fillCV(n, n, ""); //$NON-NLS-1$
        final CombinedValues ret[] = new CombinedValues[this.cv.size()];
        this.cv.values().toArray(ret);
        return ret;
    }
}
