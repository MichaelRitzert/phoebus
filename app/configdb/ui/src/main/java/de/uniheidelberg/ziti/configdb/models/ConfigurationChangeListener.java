package de.uniheidelberg.ziti.configdb.models;

public interface ConfigurationChangeListener
{
    public void nodeChanged(final NodeData node);

    public void treeChanged();
}
