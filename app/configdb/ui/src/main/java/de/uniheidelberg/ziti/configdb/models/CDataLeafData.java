package de.uniheidelberg.ziti.configdb.models;

import de.uniheidelberg.ziti.configdb.io.DBReader;

public class CDataLeafData extends LeafData
{
    private static final int INVALID_ID = -1;
    protected int cdata_id;
    protected long size;

    protected byte[] data = null;

    public CDataLeafData(final NodeData parent, final String name,
            final byte[] data)
    {
        super(parent, name);
        this.cdata_id = INVALID_ID;
        this.data = data;
        this.size = this.data.length;
    }

    // TODO: implement clone() ?
    // depends on whether byte[] is correctly cloned by default.

    // from other CData
    public CDataLeafData(final NodeData parent, final String name,
            final CDataLeafData old)
    {
        super(parent, name);
        old.moveHistory(this);
        this.cdata_id = old.cdata_id;
        this.data = old.data;
        this.size = old.size;
    }

    public CDataLeafData(final NodeData parent, final String name, int cdata_id,
            long size)
    {
        super(parent, name);
        this.cdata_id = cdata_id;
        this.size = size;
    }

    @Override
    public boolean compareValues(LeafData other)
    {
        if (!(other instanceof CDataLeafData))
        {
            return false;
        }
        return this.cdata_id == ((CDataLeafData) other).cdata_id;
    }

    public byte[] get() throws Exception
    {
        if (null != this.data)
        {
            return this.data;
        }

        if (this.size > 2147483647)
        {
            throw new Exception("Data too large.");
        }
        // keep a copy.
        this.data = new byte[(int) this.size];

        try (DBReader reader = new DBReader())
        {
            reader.getCData(this.cdata_id, (int) this.size, this.data);
        }
        return this.data;
    }

    public int getCDataId()
    {
        return this.cdata_id;
    }

    public long getSize()
    {
        return this.size;
    }

    public boolean isCDataDirty()
    {
        return INVALID_ID == this.cdata_id;
    }

    /**
     * @throws Exception
     * @since 0.2.1
     */
    public void set(final byte[] _data) throws Exception
    {
        if (_data.length > 2147483647)
        {
            throw new Exception("Data too large.");
        }
        this.data = _data;
        this.size = _data.length;
        this.cdata_id = INVALID_ID;
        invalidate();
    }

    public void setCDataId(int cdata_id)
    {
        // this is called from the database writer after inserting the cdata.
        // do not invalidate anything.
        this.cdata_id = cdata_id;
    }

    @Override
    public String toString()
    {
        String s = "/CDATA: " + Long.toString(this.size) + " bytes" + "/"; //$NON-NLS-1$ //$NON-NLS-3$
        if (null != this.data)
        {
            s += " (loaded)";
        }
        return s;
    }

    @Override
    public String type()
    {
        return "cdata"; //$NON-NLS-1$
    }
}
