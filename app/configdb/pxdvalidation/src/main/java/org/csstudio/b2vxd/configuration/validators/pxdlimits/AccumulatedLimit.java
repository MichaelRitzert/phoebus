package org.csstudio.b2vxd.configuration.validators.pxdlimits;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

class AccumulatedLimit
{
    enum Comparator
    {
        less, less_equal, equal, greater_equal, greater;

        @Override
        public String toString()
        {
            switch (this)
            {
            case equal:
                return "==";
            case greater:
                return ">";
            case greater_equal:
                return ">=";
            case less:
                return "<";
            case less_equal:
                return "<=";
            }
            // never reached
            return null;
        }
    }

    static final Logger LOGGER = Logger
            .getLogger(AccumulatedLimit.class.getName());

    /** Key: PV suffix, value: negative? */
    Map<String, Boolean> entries;

    /** The limit to be compared to. */
    double value;
    /** The absolute value of the sum is to be compared. */
    boolean absoluteLimit;

    Comparator comparator;

    /**
     * Implementation of a validator that sums up a set up values and compares
     * the sum with a fixed value. The entries are defined as PV name suffixes.
     * 
     * Contributions can also be negative, and the comparison can consider the
     * absolute value of the sum.
     * 
     * XML format: <limit> <entry>:sw-refin:VOLT:cur</entry>
     * <entry negative="yes">:sw-sub:VOLT:cur</entry>
     * <value mode="leq">2.1</value> </limit>
     * 
     * @param n
     *            Element containing the defining <limit> node.
     */
    public AccumulatedLimit(final Node n)
    {
        super();

        this.entries = new HashMap<>();
        if (!(n instanceof Element)) throw new RuntimeException(
                "Invalid XML format: wrong limit element.");
        final Element e = (Element) n;
        final NodeList eNodes = e.getElementsByTagName("entry"); //$NON-NLS-1$
        if (1 > eNodes.getLength()) throw new RuntimeException(
                "Invalid XML format: not at least one entry node below limit node.");
        for (int i = 0; i < eNodes.getLength(); ++i)
        {
            final Node n2 = eNodes.item(i);
            final Node a = n2.getAttributes().getNamedItem("negative"); //$NON-NLS-1$
            if (null != this.entries.put(n2.getTextContent(),
                    (null != a) && ("yes".equals(a.getTextContent())))) //$NON-NLS-1$
            {
                throw new RuntimeException(
                        "Invalid XML format: duplicate suffix.");
            }
        }

        final NodeList vNodes = e.getElementsByTagName("value"); //$NON-NLS-1$
        if (1 != vNodes.getLength()) throw new RuntimeException(
                "Invalid XML format: not exactly one value node.");
        // exception simply propagates
        this.value = Double.parseDouble(vNodes.item(0).getTextContent());
        final NamedNodeMap vAttrs = vNodes.item(0).getAttributes();
        this.absoluteLimit = "yes" //$NON-NLS-1$
                .equals(vAttrs.getNamedItem("absolute").getTextContent()); // $NON-NLS-2$
        final Node mNode = vAttrs.getNamedItem("mode"); //$NON-NLS-1$
        if (null == mNode) throw new RuntimeException(
                "Invalid XML format: no comparison mode");
        switch (mNode.getTextContent())
        {
        case "lt": //$NON-NLS-1$
            this.comparator = Comparator.less;
            break;
        case "leq": //$NON-NLS-1$
            this.comparator = Comparator.less_equal;
            break;
        case "eq": //$NON-NLS-1$
            this.comparator = Comparator.equal;
            break;
        case "geq": //$NON-NLS-1$
            this.comparator = Comparator.greater_equal;
            break;
        case "gt": //$NON-NLS-1$
            this.comparator = Comparator.greater;
            break;
        default:
            throw new RuntimeException(
                    "Invalid XML format: unknown comparator.");
        }
    }

    /**
     * Check if the limit definition applies to the PV.
     * 
     * @param pvName
     *            The PV name to check.
     * @return null if the limit doesn't apply, the prefix otherwise.
     */
    public String appliesTo(final String pvName)
    {
        for (String suffix : this.entries.keySet())
        {
            if (pvName.endsWith(suffix))
            {
                return pvName.substring(0, pvName.length() - suffix.length());
            }
        }
        return null;
    }

    @Override
    public String toString()
    {
        StringBuilder sb = new StringBuilder("Limit \"");
        if (this.absoluteLimit) sb.append("|");
        for (Map.Entry<String, Boolean> e : this.entries.entrySet())
        {
            sb.append(e.getValue() ? '-' : '+');
            sb.append(e.getKey());
        }
        if (this.absoluteLimit) sb.append("|");
        sb.append(this.comparator);
        sb.append(this.value);
        sb.append('"');
        return sb.toString();
    }
}
