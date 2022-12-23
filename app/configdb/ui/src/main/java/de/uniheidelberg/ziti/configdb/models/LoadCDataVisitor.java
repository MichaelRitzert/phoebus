package de.uniheidelberg.ziti.configdb.models;

// load all CData and update the XML tree.
public class LoadCDataVisitor implements LeafVisitor
{

    @Override
    public boolean visit(LeafData n, Object userData)
    {
        if (n instanceof CDataLeafData)
        {
            final CDataLeafData cd = (CDataLeafData) n;
            try
            {
                cd.get();
            }
            catch (final Exception e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        }
        return true;
    }

}
