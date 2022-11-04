package de.uniheidelberg.ziti.configdb.models;

public abstract class LeafData extends NodeData
{
    LeafData(final NodeData parent, final String name)
    {
        super(parent, name);
    }

    @Override
    public boolean acceptVisitor(LeafVisitor v, Object userData)
    {
        return v.visit(this, userData);
    }

    public abstract boolean compareValues(final LeafData other);

    @Override
    public void expireCaches()
    {
        super.expireCaches();
    }

    @Override
    public String getPVNameContribution()
    {
        return this.attributes.getOrDefault(ConfigurationTree.pvNameKey,
                getName());
    }

    public String getPVName()
    {
        // TODO: reintroduce the cache
        String pvname = getPVNameContribution();
        for (NodeData n = getParent(); null != n; n = n.getParent())
        {
            final String pvprefix = n.getPVNameContribution();
            if (null != pvprefix)
            {
                pvname = pvprefix + pvname;
            }
        }
        return pvname;
    }

    public String getUnit()
    {
        return this.attributes.getOrDefault(ConfigurationTree.ATTRIB_UNIT, ""); //$NON-NLS-1$
    }

    @Override
    public boolean isLeaf()
    {
        return true;
    }

    /** Copy the history links to a successor node. */
    public void moveHistory(final LeafData newLd)
    {
        if (hasPredecessor())
        {
            newLd.predecessor = this.predecessor;
        }
        else if (!isDirty())
        {
            newLd.predecessor = getId();
        }
    }

    public abstract String type();
}
