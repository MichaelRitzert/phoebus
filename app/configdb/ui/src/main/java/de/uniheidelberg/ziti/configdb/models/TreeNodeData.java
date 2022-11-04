package de.uniheidelberg.ziti.configdb.models;

import java.util.stream.Collectors;

import javafx.collections.ObservableList;
import javafx.scene.control.TreeItem;

public class TreeNodeData extends TreeItem<NodeData>
{
    public TreeNodeData(NodeData nd)
    {
        super(nd);
    }

    boolean childrenKnown = false;

    @Override
    public ObservableList<TreeItem<NodeData>> getChildren()
    {
        if (!childrenKnown)
        {
            childrenKnown = true;
            try
            {
                super.getChildren().setAll(this.getValue().children.stream().filter(nd -> !nd.isLeaf())
                        .map(TreeNodeData::new).collect(Collectors.toList()));
            }
            catch (Throwable e)
            {
                e.printStackTrace();
                return null;
            }
        }
        return super.getChildren();

    }

    @Override
    public boolean isLeaf()
    {
        // We cannot descend further if all our children are leaves.
        return getValue().children.stream().map(NodeData::isLeaf).allMatch(l->l);
    }
}
