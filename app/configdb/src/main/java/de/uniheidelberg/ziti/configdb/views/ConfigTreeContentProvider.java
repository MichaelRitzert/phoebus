package de.uniheidelberg.ziti.configdb.views;

import java.util.LinkedList;
import java.util.List;
import java.util.Vector;

import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Display;

import de.uniheidelberg.ziti.configdb.models.ConfigurationChangeListener;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;

public class ConfigTreeContentProvider
        implements ITreeContentProvider, ConfigurationChangeListener
{
    private final List<NodeData> registrations;
    Viewer viewer;

    public ConfigTreeContentProvider()
    {
        super();
        this.registrations = new LinkedList<>();
    }

    @Override
    public void dispose()
    {
        for (final NodeData nd : this.registrations)
        {
            nd.removeListener(this);
        }
    }

    @Override
    public Object[] getChildren(Object arg0)
    {
        final Vector<NodeData> ret = new Vector<>();
        for (NodeData nd : (NodeData) arg0)
        {
            if (nd.isLeaf())
            {
                continue;
            }
            ret.add(nd);
            nd.addListener(this);
            this.registrations.add(nd);
        }
        ret.sort((NodeData nd1, NodeData nd2) -> {
            // add \0 to make sure that the PV name contribution doesn't mix
            // with the actual name:
            // <a pvprefix="z"> should still come before <ab>.
            // without \0 az would be after ab.
            final String txt1 = nd1.getName() + '\0'
                    + nd1.getPVNameContribution();
            final String txt2 = nd2.getName() + '\0'
                    + nd2.getPVNameContribution();
            return txt1.compareToIgnoreCase(txt2);
        });

        return ret.toArray();
    }

    // given the object passed to TreeViewer.setInput, return the list of root
    // elements.
    // in our case, we expect only a single item.
    @Override
    public Object[] getElements(Object arg0)
    {
        final NodeData nd = ((ConfigurationTree) arg0).rootNode();
        nd.addListener(this);
        this.registrations.add(nd);
        return new Object[] { nd };
    }

    @Override
    public Object getParent(Object arg0)
    {
        return ((NodeData) arg0).getParent();
    }

    @Override
    public boolean hasChildren(Object arg0)
    {
        return getChildren(arg0).length > 0;
    }

    @Override
    public void inputChanged(Viewer newViewer, Object oldObj, Object newObj)
    {
        this.viewer = newViewer;
    }

    @Override
    public void nodeChanged(NodeData node)
    {
        if (this.viewer instanceof StructuredViewer)
        {
            Display.getDefault().asyncExec(
                    () -> ((StructuredViewer) this.viewer).update(node, null));

        }
    }

    @Override
    public void treeChanged()
    {
        // nothing to do, here
    }
}