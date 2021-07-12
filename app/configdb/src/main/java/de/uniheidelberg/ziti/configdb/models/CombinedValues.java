package de.uniheidelberg.ziti.configdb.models;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CombinedValues
{
    public final NodeData root;
    public final String key;
    public LeafData value;
    private boolean valuesIdentical;
    private boolean typesIdentical;
    public String unit;
    private boolean unitsIdentical;
    public Map<String, List<LeafData>> all_entries;
    public String pvNames;

    public CombinedValues(final NodeData root, final String key,
            final String location, LeafData value)
    {
        this.root = root;
        this.key = key;
        this.value = value;
        this.valuesIdentical = true;
        this.typesIdentical = true;
        this.unit = value.getUnitAttribute();
        this.unitsIdentical = true;
        this.pvNames = new String();
        this.all_entries = new TreeMap<>();
        addEntry(location, value);
    }

    public void addEntry(final String location, LeafData data)
    {
        buildPvNames(data);
        if (!this.all_entries.containsKey(location))
        {
            this.all_entries.put(location, new ArrayList<LeafData>());
        }
        this.all_entries.get(location).add(data);

        if (!this.valuesIdentical)
        {
            return;
        }
        if (!this.typesIdentical)
        {
            return;
        }

        if (this.value.getClass() != data.getClass())
        {
            this.typesIdentical = false;
            this.valuesIdentical = false;
            return;
        }

        this.valuesIdentical = this.value.compareValues(data);

        if (!this.unitsIdentical)
        {
            return;
        }
        final String newUnit = data.getUnitAttribute();
        if (null == newUnit)
        {
            this.unitsIdentical = (null == this.unit);
        }
        else
        {
            this.unitsIdentical = newUnit.equals(this.unit);
        }
    }

    private void buildPvNames(LeafData data)
    {
        if (!this.pvNames.isEmpty())
        {
            this.pvNames = this.pvNames.concat("\n"); //$NON-NLS-1$
        }
        this.pvNames = this.pvNames
                .concat(data.getPVName() + " " + data.toString()); //$NON-NLS-1$
        final String pvunit = data.getUnitAttribute();
        if (null != pvunit)
        {
            this.pvNames = this.pvNames.concat(" " + pvunit); //$NON-NLS-1$
        }
    }

    public int count()
    {
        int c = 0;
        for (final Map.Entry<String, List<LeafData>> e : this.all_entries
                .entrySet())
        {
            c += e.getValue().size();
        }
        return c;
    }

    public boolean getTypesIdentical()
    {
        return this.typesIdentical;
    }

    public boolean getUnitsIdentical()
    {
        return this.unitsIdentical;
    }

    public boolean getValuesIdentical()
    {
        return this.valuesIdentical;
    }

    public boolean isAtTopLevel()
    {
        return this.all_entries.containsKey(""); //$NON-NLS-1$
    }

    public void removeNode(LeafData oldData)
    {
        for (final Map.Entry<String, List<LeafData>> e : this.all_entries
                .entrySet())
        {
            e.getValue().remove(oldData);
        }
    }

    public void replaceNode(LeafData oldData, LeafData newData)
    {
        for (final Map.Entry<String, List<LeafData>> e : this.all_entries
                .entrySet())
        {
            if (e.getValue().remove(oldData))
            {
                e.getValue().add(newData);
            }
        }
    }
}
