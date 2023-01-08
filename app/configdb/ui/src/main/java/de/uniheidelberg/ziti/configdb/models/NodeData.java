package de.uniheidelberg.ziti.configdb.models;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class NodeData implements Cloneable, Iterable<NodeData>
{
    /**
     * Magic ID used to mark a non-existing node.
     *
     * @since models version 0.1.5
     */
    final static public long NULL_NODE = -1;

    private Optional<Long> id = Optional.empty();
    private List<ConfigurationChangeListener> listeners = new LinkedList<>();

    protected Optional<Long> predecessor = Optional.empty();

    /** The parent of this node, or null for the root node. */
    protected NodeData parent = null;
    protected Map<String, String> attributes = new HashMap<>();
    /** Children of this node. */
    protected Set<NodeData> children = new HashSet<>();
    protected String name = "";

    private boolean initMode = false;

    public NodeData()
    {
    }

    public NodeData(final NodeData parent, final String name)
    {
        this.name = name;
        if (null != parent)
        {
            parent.addChild(this);
        }
    }

    public NodeData(final String name)
    {
        this(null, name);
    }

    public boolean acceptVisitor(LeafVisitor v, Object userData)
    {
        for (final NodeData child : this.children)
        {
            if (!child.acceptVisitor(v, userData))
            {
                return false;
            }
        }
        return true;
    }

    public void addAttribute(String attributeName, String attributeValue)
    {
        this.attributes.put(attributeName, attributeValue);
        invalidate();
    }

    public void addChild(final NodeData child)
    {
        if (null != child.parent)
        {
            throw new IllegalArgumentException("No orphan.");
        }
        if (this.isLeaf())
        {
            throw new IllegalArgumentException("Cannot add node to leaf.");
        }
        this.children.add(child);
        child.parent = this;
        invalidate();
    }

    public void addListener(ConfigurationChangeListener listener)
    {
        this.listeners.add(listener);
    }

    public void attributesChanged()
    {
        expireCaches();
    }

    @Override
    public NodeData clone() throws CloneNotSupportedException
    {
        /*
         * This is a really bad implementation, since after new = old.clone(),
         * old == new doesn't hold. But it is convenient for the moment.
         */
        NodeData nd = (NodeData) super.clone();
        nd.attributes = this.attributes.entrySet().parallelStream()
                .collect(Collectors.toMap(e -> new String(e.getKey()),
                        e -> new String(e.getValue())));
        nd.children = this.children.parallelStream().map(c -> {
            try
            {
                final NodeData nc = c.clone();
                nc.parent = nd;
                return nc;
            }
            catch (CloneNotSupportedException e)
            {
                // not going to happen
                return null;
            }
        }).collect(Collectors.toSet());
        nd.id = Optional.empty();
        nd.listeners = new LinkedList<>();
        nd.name = new String(this.name);
        nd.parent = null;
        nd.predecessor = this.predecessor;
        return nd;
    }

    /**
     * expire all data cached in this node that depends on information further
     * up the tree.
     */
    public void expireCaches()
    {
        this.children.forEach(NodeData::expireCaches);
    }

    /** @since 0.4.1 */
    public final Set<NodeData> findChildren(final String regex)
    {
        return this.children.stream().filter(e -> e.getName().matches(regex))
                .collect(Collectors.toSet());
    }

    private void fireNotifications()
    {
        this.listeners.forEach(l -> l.nodeChanged(this));
    }

    /**
     * Get the value of one of the node's attributes.
     * 
     * @param attr
     *            The attribute to retrieve.
     * @return The attribute value, or null if the attribute is not found.
     */
    public String getAttribute(final String attr)
    {
        return this.attributes.getOrDefault(attr, null);
    }

    /**
     * Get all defined attributes.
     * 
     * @return A map of name/value pairs.
     */
    public Map<String, String> getAttributes()
    {
        Map<String, String> ret = new HashMap<>();
        ret.putAll(this.attributes);
        return ret;
    }

    /**
     * Get a textual representation of all attributes.
     * 
     * @return A String containing all name/value pairs of the attributes.
     */
    public String getAttributeString()
    {
        return this.attributes.entrySet().stream()
                .map(es -> es.getKey() + "=" + es.getValue())
                .collect(Collectors.joining("; "));
    }

    /** Return the full name of the node, i.e. including the attributes. */
    public String getFullNodeName()
    {
        final StringBuilder ret = new StringBuilder();
        ret.append(getName());
        final String attrs = getAttributeString();
        if (!attrs.isEmpty())
        {
            ret.append(" "); //$NON-NLS-1$
            ret.append(attrs);
        }
        return ret.toString();
    }

    public Optional<Long> getId()
    {
        return this.id;
    }

    /**
     * @return the nodeName
     */
    public String getName()
    {
        return this.name;
    }

    /** Get the path without the actual node name. */
    public String getNodePath()
    {
        return getNodePath("/"); //$NON-NLS-1$
    }

    /** Get the path without the actual node name. */
    public String getNodePath(final String separator)
    {
        if (null == getParent())
        {
            return ""; //$NON-NLS-1$
        }
        final List<String> stack = new LinkedList<>();
        for (NodeData p = getParent(); p != null; p = p.getParent())
        {
            stack.add(0, p.getFullNodeName());
        }
        return separator
                + stack.stream().collect(Collectors.joining(separator));
    }

    /** Get the full path including the node name. */
    public String getNodePathAndName()
    {
        return getNodePathAndName("/"); //$NON-NLS-1$
    }

    /** Get the full path including the node name. */
    public String getNodePathAndName(final String separator)
    {
        return getNodePath(separator) + separator + getFullNodeName();
    }

    /**
     * Get the text content, or null for non-leaf nodes.
     * 
     * @return a textual representation of the stored data.
     */
    public String getNodeValue()
    {
        return null;
    }

    public int getNumChildren()
    {
        return this.children.size();
    }

    public NodeData getParent()
    {
        return this.parent;
    }

    public Optional<Long> getPredecessor()
    {
        return this.predecessor;
    }

    public String getPVNameContribution()
    {
        return this.attributes.getOrDefault(ConfigurationTree.pvPrefixKey, ""); //$NON-NLS-1$
    }

    public String getUnitAttribute()
    {
        return getAttribute(ConfigurationTree.ATTRIB_UNIT);
    }

    public boolean hasPredecessor()
    {
        return getPredecessor().isPresent();
    }

    protected void invalidate()
    {
        if (this.initMode)
        {
            return;
        }
        // remember the old id, if known
        this.id.ifPresent(i -> this.predecessor = Optional.of(i));
        this.id = Optional.empty();

        // propagate the status change up the tree
        final NodeData p = getParent();
        if (p != null)
        {
            p.invalidate();
        }

        fireNotifications();
    }

    /**
     * @return true, if changed since being read from the database, or read from
     *         an XML file.
     */
    public boolean isDirty()
    {
        return !getId().isPresent();
    }

    public boolean isEquivalent(final NodeData other)
    {
        if (this.getClass() != other.getClass())
        {
            return false;
        }
        if (!this.getName().equals(other.getName()))
        {
            return false;
        }
        if (this.isLeaf() && !this.getNodeValue().equals(other.getNodeValue()))
        {
            return false;
        }
        return this.attributes.equals(other.attributes);
    }

    public boolean isLeaf()
    {
        return false;
    }

    @Override
    public Iterator<NodeData> iterator()
    {
        return this.children.iterator();
    }

    public void removeAttribute(String attributeName)
    {
        this.attributes.remove(attributeName);
    }

    public void removeChild(final NodeData child)
    {
        if (!this.children.remove(child))
        {
            throw new IllegalArgumentException("No child of mine.");
        }
        invalidate();
    }

    public void removeListener(ConfigurationChangeListener listener)
    {
        this.listeners.remove(listener);
    }

    public void replaceChild(final NodeData oldNode, final NodeData newNode)
    {
        if (null != newNode.parent)
        {
            throw new IllegalArgumentException("No orphan.");
        }
        if (!this.children.remove(oldNode))
        {
            throw new IllegalArgumentException("No child of mine.");
        }
        newNode.setParent(this);
        this.children.add(newNode);
        invalidate();
    }

    public void setAttributes(final Map<String, String> attributes)
    {
        if (!this.attributes.equals(attributes))
        {
            this.attributes = attributes;
            invalidate();
        }
    }

    public void setId(long id)
    {
        this.id.ifPresent(i -> this.predecessor = Optional.of(i));
        this.id = Optional.of(id);
        // might just have gone from dirty to clean => send notifications.
        fireNotifications();
    }

    /**
     * Activate the "Initialization Mode".
     * 
     * In this mode, the automatic invalidation is disabled. Disabling the init
     * mode propagates down the tree.
     * 
     * @param active
     *            Enable or disable.
     */
    public void setInitMode(boolean active)
    {
        this.initMode = active;
        if (!this.initMode) this.children.forEach(c -> c.setInitMode(false));
    }

    /**
     * @param nodeName
     *            the name to set
     */
    public void setName(final String name)
    {
        if (!this.name.equals(name))
        {
            this.name = name;
            invalidate();
        }
    }

    private void setParent(final NodeData parent)
    {
        if (null != this.parent)
        {
            throw new IllegalArgumentException("No orphan.");
        }
        invalidate();
        this.parent = parent;
    }
}
