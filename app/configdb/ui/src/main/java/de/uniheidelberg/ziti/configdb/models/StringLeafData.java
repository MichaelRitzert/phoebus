package de.uniheidelberg.ziti.configdb.models;

public class StringLeafData extends LeafData
{
    protected String value;

    public StringLeafData(final NodeData parent, final String name,
            String value)
    {
        super(parent, name);
        this.value = value;
    }

    @Override
    public StringLeafData clone() throws CloneNotSupportedException
    {
        StringLeafData sd = (StringLeafData) super.clone();
        sd.value = new String(this.value);
        return sd;
    }

    @Override
    public boolean compareValues(LeafData other)
    {
        if (!(other instanceof StringLeafData))
        {
            return false;
        }
        return this.value.equals(((StringLeafData) other).value);
    }

    public String getValue()
    {
        return this.value;
    }

    public void setValue(String value)
    {
        if (value == this.value)
        {
            return;
        }
        this.value = value;
        invalidate();
    }

    @Override
    public String toString()
    {
        return this.value;
    }

    @Override
    public String type()
    {
        return "string"; //$NON-NLS-1$
    }
}
