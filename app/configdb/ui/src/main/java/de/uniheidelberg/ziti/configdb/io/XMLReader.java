package de.uniheidelberg.ziti.configdb.io;

import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.Optional;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.StringLeafData;

public class XMLReader
{
    public final static String userDataKey = "nodedata"; //$NON-NLS-1$

    public final static String TYPE_BASE64 = "base64"; //$NON-NLS-1$
    public final static String TYPE_CDATA = "cdata"; //$NON-NLS-1$
    public final static String TYPE_DOUBLE = "double"; //$NON-NLS-1$
    public final static String TYPE_INTEGER = "int"; //$NON-NLS-1$
    public final static String TYPE_STRING = "string"; //$NON-NLS-1$

    private static Optional<LeafData> buildLeafNodeData(final Node node)
    {
        // config:type given
        final NamedNodeMap attrs = node.getAttributes();
        final Node typeattr = attrs.getNamedItemNS(ConfigurationTree.configURN,
                "type"); //$NON-NLS-1$
        if (typeattr != null)
        {
            switch (typeattr.getNodeValue())
            {
            case TYPE_BASE64:
                return Optional.ofNullable(createCDataNode(node, true));
            case TYPE_CDATA:
                return Optional.ofNullable(createCDataNode(node, false));
            case TYPE_DOUBLE:
                return Optional.ofNullable(createDoubleNode(node, true));
            case TYPE_INTEGER:
                return Optional.ofNullable(createIntNode(node, true));
            case TYPE_STRING:
                return Optional.ofNullable(createStringNode(node));
            default:
                // unknown type
                return Optional.empty();
            }
        }

        // config:type not given => try to infer from the value
        if (node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE)
        {
            return Optional.ofNullable(createCDataNode(node, false));
        }
        LeafData ld = null;
        ld = createIntNode(node, false);
        if (null == ld)
        {
            ld = createDoubleNode(node, false);
        }
        if (null == ld)
        {
            ld = createStringNode(node);
        }
        return Optional.ofNullable(ld);
    }

    // this function is called recursively to traverse all nodes in the tree
    private static boolean buildNodeData(final Node node)
    {
        NodeData nd;
        if (isLeaf(node))
        {
            final Optional<LeafData> ld = buildLeafNodeData(node);
            if (!ld.isPresent())
            {
                return false;
            }
            nd = ld.get();
        } else {
            nd = new NodeData(getParentNodeData(node), node.getNodeName());
        }
        node.setUserData(userDataKey, nd, null);

        // copy attributes
        final NamedNodeMap attrs = node.getAttributes();
        for (int i = 0; i < attrs.getLength(); ++i)
        {
            final Node attr = attrs.item(i);
            final String prefix = attr.getPrefix();
            // ignore attributes in these two namespaces.
            if (prefix != null
                    && prefix.equals(ConfigurationTree.configNamespace))
            {
                continue;
            }
            if (prefix != null && prefix.equals("xmlns")) //$NON-NLS-1$
            {
                continue;
            }
            nd.addAttribute(attr.getNodeName(), attr.getNodeValue());
        }

        if (isLeaf(node)) {
            return true;
        }

        for (Node n = node.getFirstChild(); n != null; n = n.getNextSibling())
        {
            if (isTrueChild(n))
            {
                if (!buildNodeData(n))
                {
                    return false;
                }
            }
        }
        return true;
    }

    private static CDataLeafData createCDataNode(Node node, boolean base64)
    {
        byte[] content = node.getTextContent().getBytes();
        if (base64)
        {
            Base64.Decoder e = Base64.getDecoder();
            try
            {
                content = e.decode(content);
            }
            catch (Exception ex)
            {
                return null;
            }
        }
        final CDataLeafData nd = new CDataLeafData(getParentNodeData(node),
                node.getNodeName(), content);
        return nd;
    }

    private static DoubleLeafData createDoubleNode(final Node node,
            final boolean force)
    {
        try
        {
            final Double d = Double.parseDouble(node.getTextContent());
            final DoubleLeafData nd = new DoubleLeafData(
                    getParentNodeData(node), node.getNodeName(), d);
            return nd;
        }
        catch (final NumberFormatException e)
        {
            if (force)
            {
                throw new RuntimeException(
                        Messages.ConfigurationTree_InvalidDouble);
            }
            return null;
        }
    }

    private static IntegerLeafData createIntNode(final Node node,
            final boolean force)
    {
        try
        {
            final Long l = Long.parseLong(node.getTextContent());
            final IntegerLeafData nd = new IntegerLeafData(
                    getParentNodeData(node), node.getNodeName(), l);
            return nd;
        }
        catch (final NumberFormatException e)
        {
            if (force)
            {
                throw new RuntimeException(
                        Messages.ConfigurationTree_InvalidInt);
            }
            return null;
        }
    }

    public static StringLeafData createStringNode(final Node node)
    {
        final StringLeafData nd = new StringLeafData(getParentNodeData(node),
                node.getNodeName(), node.getTextContent());
        return nd;
    }

    private static NodeData getParentNodeData(final Node node)
    {
        final Node p = node.getParentNode();
        NodeData parent = null;
        if (p != null && p.getNodeType() != Node.DOCUMENT_NODE)
        {
            parent = (NodeData) p.getUserData(userDataKey);
        }
        return parent;
    }

    static public boolean isLeaf(final Node n)
    {
        if (!n.hasChildNodes())
        {
            return false;
        }
        if (n.getChildNodes().getLength() != 1)
        {
            return false;
        }
        if (n.getFirstChild().getNodeType() != Node.TEXT_NODE)
        {
            return n.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE;
        }
        return true;
    }

    // no leaf nodes
    static public boolean isTreeChild(final Node n)
    {
        if (isLeaf(n))
        {
            return false;
        }
        return isTrueChild(n);
    }

    // ignore XML comments, and pure text nodes
    static public boolean isTrueChild(final Node n)
    {
        final short type = n.getNodeType();
        if (type == Node.COMMENT_NODE)
        {
            return false;
        }
        if (type == Node.TEXT_NODE)
        {
            return false;
        }
        if (type == Node.CDATA_SECTION_NODE)
        {
            return false;
        }
        return true;
    }

    public NodeData read(final String fileName)
            throws ParserConfigurationException, SAXException, IOException
    {
        final DocumentBuilderFactory factory = DocumentBuilderFactory
                .newInstance();
        factory.setNamespaceAware(true);
        final DocumentBuilder builder = factory.newDocumentBuilder();
        final Document doc = builder.parse(new File(fileName));
        doc.getDocumentElement().normalize();
        if (!buildNodeData(doc.getDocumentElement()))
        {
            throw new RuntimeException("Failed to parse the XML file.");
        }
        return (NodeData) doc.getDocumentElement().getUserData(userDataKey);
    }
}
