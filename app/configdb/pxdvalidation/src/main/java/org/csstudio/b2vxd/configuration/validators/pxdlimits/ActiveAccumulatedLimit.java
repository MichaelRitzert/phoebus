package org.csstudio.b2vxd.configuration.validators.pxdlimits;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator.ValidationMessage;

/** One AccumulatedLimit that is currently being processed. */
class ActiveAccumulatedLimit
{
    static final Logger LOGGER = Logger
            .getLogger(ActiveAccumulatedLimit.class.getName());
    /** The prefix. */
    private String prefix;

    /** The sum accumulated so far. */
    private double sum = 0.0;
    private Map<String, Boolean> remainingEntries;

    final private AccumulatedLimit limit;

    public ActiveAccumulatedLimit(final AccumulatedLimit limit, String prefix)
    {
        this.limit = limit;
        this.prefix = prefix;
        this.remainingEntries = new HashMap<String, Boolean>(limit.entries);
        LOGGER.fine("Starting evaluation of " + this);
    }

    boolean compare(List<ValidationMessage> result)
    {
        final double toCompare = this.limit.absoluteLimit ? Math.abs(this.sum)
                : this.sum;
        boolean ok = false;
        switch (this.limit.comparator)
        {
        case equal:
            ok = (toCompare == this.limit.value);
            break;
        case greater:
            ok = (toCompare > this.limit.value);
            break;
        case greater_equal:
            ok = (toCompare >= this.limit.value);
            break;
        case less:
            ok = (toCompare < this.limit.value);
            break;
        case less_equal:
            ok = (toCompare <= this.limit.value);
            break;
        }
        LOGGER.finer("Comparing " + this + ", sum " + toCompare + " => " + ok);
        if (!ok)
        {
            result.add(new ValidationMessage(null,
                    "Accumulated limit failed for prefix " + this.prefix + ": "
                            + this.limit.toString()));
        }
        return ok;
    }

    /**
     * Handle another PV.
     * 
     * @param d
     *            The PV to handle.
     * @param result
     * @return true if this was the last missing PV.
     */
    public boolean handlePV(LeafData d, final List<ValidationMessage> result)
    {
        final String suffix = d.getPVName().substring(this.prefix.length());
        final Boolean negative = this.remainingEntries.get(suffix);
        if (null == negative)
        {
            throw new IllegalArgumentException(
                    "PV not considered for this limit.");
        }

        double value = 4.0;
        if (d instanceof DoubleLeafData)
        {
            value = ((DoubleLeafData) d).getValue();
        }
        else if (d instanceof IntegerLeafData)
        {
            value = ((IntegerLeafData) d).getValue();
        }
        else
        {
            result.add(new ValidationMessage(d,
                    "Invalid type for node mentioned in limit definition."));
        }
        this.sum += negative ? -value : value;
        LOGGER.finest(this + " handling " + suffix + " = " + value + " => "
                + this.sum);
        this.remainingEntries.remove(suffix);
        return this.remainingEntries.isEmpty();
    }

    public boolean isInstanceOf(AccumulatedLimit limit)
    {
        return this.limit == limit;
    }

    @Override
    public String toString()
    {
        return this.limit.toString() + ", prefix " + this.prefix;
    }
}
