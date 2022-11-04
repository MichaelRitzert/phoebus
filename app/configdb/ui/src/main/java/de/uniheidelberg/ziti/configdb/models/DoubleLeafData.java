package de.uniheidelberg.ziti.configdb.models;

import java.util.logging.Logger;

import de.uniheidelberg.ziti.configdb.Messages;

public class DoubleLeafData extends LeafData
{
    private final static Logger log = Logger
            .getLogger(DoubleLeafData.class.getName());
    protected double max = Double.NaN, min = Double.NaN;

    protected double value;

    public DoubleLeafData(final NodeData parent, final String name,
            double value)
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
        if (!(other instanceof DoubleLeafData))
        {
            return false;
        }
        return this.value == ((DoubleLeafData) other).value;
    }

    public double getMax()
    {
        return this.max;
    }

    public double getMin()
    {
        return this.min;
    }

    public double getValue()
    {
        return this.value;
    }

    private void initLimits()
    {
        this.max = parseAttribute(ConfigurationTree.ATTRIB_MAX);
        if (!Double.isNaN(this.max) && this.value > this.max)
        {
            log.warning(String.format(Messages.DoubleLeafData_InitialBadMax,
                    getNodePathAndName(), Double.toString(this.value),
                    Double.toString(this.max)));
        }
        this.min = parseAttribute(ConfigurationTree.ATTRIB_MIN);
        if (!Double.isNaN(this.min) && this.value < this.min)
        {
            log.warning(String.format(Messages.DoubleLeafData_InitialBadMin,
                    getNodePathAndName(), Double.toString(this.value),
                    Double.toString(this.min)));
        }
    }

    private double parseAttribute(final String name)
    {
        final String attrib = this.attributes.getOrDefault(name, null);
        if (null == attrib)
        {
            return Double.NaN;
        }
        try
        {
            final Double d = Double.parseDouble(attrib);
            return d;
        }
        catch (final NumberFormatException e)
        {
            log.warning(String.format(Messages.DoubleLeafData_BadAttribute,
                    name, getNodePathAndName(), attrib));
            return Double.NaN;
        }
    }

    public void setValue(double value) throws LimitException
    {
        if (value == this.value)
        {
            return;
        }
        if (!Double.isNaN(this.max) && value > this.max)
        {
            throw new LimitException(Messages.DoubleLeafData_GreaterMax);
        }
        if (!Double.isNaN(this.min) && value < this.min)
        {
            throw new LimitException(Messages.DoubleLeafData_LessMin);
        }
        this.value = value;
        invalidate();
    }

    @Override
    public String toString()
    {
        return Double.toString(this.value);
    }

    @Override
    public String type()
    {
        return "double"; //$NON-NLS-1$
    }
}
