package de.uniheidelberg.ziti.configdb.models;

public class ConfigurationTree
{
    public final static String configNamespace = "config"; //$NON-NLS-1$

    public final static String configURN = "urn:belle2.kek.jp:dbconfig"; //$NON-NLS-1$

    public final static String pvPrefixKey = "pvprefix"; //$NON-NLS-1$
    public final static String pvNameKey = "pvname"; //$NON-NLS-1$

    public final static String ATTRIB_UNIT = "unit"; //$NON-NLS-1$
    public final static String ATTRIB_MAX = "maxlimit"; //$NON-NLS-1$
    public final static String ATTRIB_MIN = "minlimit"; //$NON-NLS-1$

    // ranges from http://www.w3.org/TR/REC-xml/
    // minus the colon (:)!
    private final static String NameStartChar = "A-Z_a-z\u00C0-\u00D6\u00D8-\u00F6\u00F8-\u02FF\u0370-\u037D\u037F-\u1FFF\u200C-\u200D\u2070-\u218F\u2C00-\u2FEF\u3001-\uD7FF\uF900-\uFDCF\uFDF0-\uFFFD"; //$NON-NLS-1$
    private final static String NameChar = "-.0-9\u00B7\u0300-\u036F\u203F-\u2040"; //$NON-NLS-1$

    @SuppressWarnings("nls")
    static public boolean isValidXMLChar(Character c)
    {
        final String s = c.toString();
        return s.matches("[" + NameStartChar + NameChar + "]");
    }

    @SuppressWarnings("nls")
    static public boolean isValidXMLName(final String s)
    {
        return s.matches(
                "^[" + NameStartChar + "][" + NameStartChar + NameChar + "]*$")
                && !s.matches("^[xX][mM][lL].*");
    }

    private NodeData rootNode;

    public ConfigurationTree()
    {
        this.rootNode = new NodeData("configuration");
    }

    public ConfigurationTree(final NodeData root)
    {
        this.rootNode = root;
    }

    public LeafData findLeafByPVName(final String pvName)
    {
        return findLeafByPVNameRecursive(pvName, this.rootNode);
    }

    private LeafData findLeafByPVNameRecursive(final String pvName,
            final NodeData root)
    {
        final String name = root.getPVNameContribution();

        if (root instanceof LeafData)
        {
            return (LeafData) (name.equals(pvName) ? root : null);
        }

        // not a leaf. Check if a pvprefix is given at this level, and only
        // continue the recursion, if it matches the start of the search string.
        String remaining;
        if (name.isEmpty())
        {
            remaining = pvName;
        }
        else
        {
            if (pvName.startsWith(name))
            {
                remaining = pvName.substring(name.length());
            }
            else
            {
                return null;
            }
        }

        for (var nd : root.getChildren())
        {
            final LeafData childresult = findLeafByPVNameRecursive(remaining,
                    nd.getValue());
            if (null != childresult)
            {
                return childresult;
            }
        }
        // none of our children yielded the match
        return null;
    }

    public NodeData rootNode()
    {
        return this.rootNode;
    }

}
