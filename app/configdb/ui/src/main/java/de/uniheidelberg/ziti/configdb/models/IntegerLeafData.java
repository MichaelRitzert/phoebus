package de.uniheidelberg.ziti.configdb.models;

import java.util.logging.Logger;

import de.uniheidelberg.ziti.configdb.Messages;

public class IntegerLeafData extends LeafData
{
    private final class ParseResult
    {
        public boolean ok;
        public long value;

        ParseResult()
        {
            this.ok = false;
            this.value = 0;
        }
    }

    private final static Logger log = Logger
            .getLogger(DoubleLeafData.class.getName());

    protected long max, min;

    protected boolean maxDefined = false, minDefined = false;
    protected long value;

    public IntegerLeafData(final NodeData parent, final String name, long value)
    {
        super(parent, name);
        this.value = value;
        initLimits();
    }

    @Override
    public void attributesChanged()
    {
        initLimits();
        super.attributesChanged();
    }

    @Override
    public boolean compareValues(LeafData other)
    {
        if (!(other instanceof IntegerLeafData))
        {
            return false;
        }
        return this.value == ((IntegerLeafData) other).value;
    }

    public long getMax()
    {
        return this.max;
    }

    public long getMin()
    {
        return this.min;
    }

    public long getValue()
    {
        return this.value;
    }

    private void initLimits()
    {
        ParseResult r = parseAttribute(ConfigurationTree.ATTRIB_MAX);
        this.max = r.value;
        this.maxDefined = r.ok;
        if (this.maxDefined && this.value > this.max)
        {
            log.warning(String.format(Messages.IntegerLeafData_InitialBadMax,
                    getNodePathAndName(), Long.toString(this.value),
                    Long.toString(this.max)));
        }
        r = parseAttribute(ConfigurationTree.ATTRIB_MIN);
        this.min = r.value;
        this.minDefined = r.ok;
        if (this.minDefined && this.value < this.min)
        {
            log.warning(String.format(Messages.IntegerLeafData_InitialBadMin,
                    getNodePathAndName(), Long.toString(this.value),
                    Long.toString(this.min)));
        }
    }

    private ParseResult parseAttribute(final String name)
    {
        final String attrib = this.attributes.getOrDefault(name, null);
        final ParseResult res = new ParseResult();
        if (null == attrib)
        {
            return res;
        }
        try
        {
            res.value = Long.parseLong(attrib);
            res.ok = true;
            return res;
        }
        catch (final NumberFormatException e)
        {
            log.warning(String.format(Messages.IntegerLeafData_BadAttribute,
                    name, getNodePathAndName(), attrib));
            return res;
        }
    }

    public void setValue(long value)
    {
        if (value == this.value)
        {
            return;
        }
        if (this.maxDefined && value > this.max)
        {
            throw new LimitException(Messages.IntegerLeafData_GreaterMax);
        }
        if (this.minDefined && value < this.min)
        {
            throw new LimitException(Messages.IntegerLeafData_LessMin);
        }
        this.value = value;
        invalidate();
    }

    @Override
    public String toString()
    {
        return Long.toString(this.value);
    }

    @Override
    public String type()
    {
        return "int"; //$NON-NLS-1$
    }
}
