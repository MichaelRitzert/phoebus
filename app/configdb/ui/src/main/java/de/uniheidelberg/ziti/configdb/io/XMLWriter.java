package de.uniheidelberg.ziti.configdb.io;

import java.io.File;
import java.util.Base64;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;

public class XMLWriter
{
    /** Add the namespace definition to the root node. */
    private void addConfigNamespace()
    {
        this.doc.getDocumentElement().setAttributeNS(
                "http://www.w3.org/2000/xmlns/", //$NON-NLS-1$
                "xmlns:" + ConfigurationTree.configNamespace, //$NON-NLS-1$
                ConfigurationTree.configURN);
    }

    /** Add an attribute in the config: namespace. */
    private static void addConfigNSAttribute(final Node node, final String name,
            final String value)
    {
        final Attr attr = node.getOwnerDocument().createAttributeNS(
                ConfigurationTree.configURN,
                ConfigurationTree.configNamespace + ":" + name); // $NON-NLS-1$
        attr.setValue(value);
        node.getAttributes().setNamedItemNS(attr);
    }

    private static void addIdAttribute(Node node, final NodeData nd)
    {
        nd.getId().ifPresent(
                id -> addConfigNSAttribute(node, "id", Long.toString(id))); // $NON-NLS-1$
    }

    /** Add the config:type attribute to an XML node. */
    private static void addTypeAttribute(Node node, final String type)
    {
        addConfigNSAttribute(node, "type", type); // $NON-NLS-1$
    }

    Document doc;

    private Node createXMLNode(final NodeData nd)
    {
        final Element n = this.doc.createElement(nd.getName());
        addIdAttribute(n, nd);

        for (Map.Entry<String, String> e : nd.getAttributes().entrySet())
        {
            final Attr attr = this.doc.createAttribute(e.getKey());
            attr.setValue(e.getValue());
            n.setAttributeNode(attr);
        }

        for (final NodeData c : nd)
        {
            if (c instanceof CDataLeafData)
            {
                n.appendChild(createXMLNode((CDataLeafData) c));
            }
            else if (c instanceof LeafData)
            {
                n.appendChild(createXMLNode((LeafData) c));
            }
            else
            {
                n.appendChild(createXMLNode(c));
            }
        }
        return n;
    }

    private Node createXMLNode(final LeafData ld)
    {
        final Node n = createXMLNode((NodeData) ld);
        n.setTextContent(ld.toString());
        addTypeAttribute(n, ld.type());
        return n;
    }

    private Node createXMLNode(final CDataLeafData ld)
    {
        final Node n = createXMLNode((NodeData) ld);
        Base64.Encoder e = Base64.getEncoder();
        try
        {
            n.setTextContent(e.encodeToString(ld.get()));
        }
        catch (Exception ex)
        {
            n.setTextContent("Conversion failed: " + ex.getMessage());
        }
        addTypeAttribute(n, "base64");
        addConfigNSAttribute(n, "cdata_id", Long.toString(ld.getCDataId()));
        return n;
    }

    public XMLWriter()
    {
    }

    /**
     * Store a configuration tree to an XML file.
     *
     * @param rootNode
     *            The root node of the tree to store.
     * @param path
     *            The path the tree should be saved to.
     * @throws ParserConfigurationException
     */
    public void saveToXml(final NodeData rootNode, final String path)
            throws ParserConfigurationException
    {
        try
        {
            final DocumentBuilderFactory factory = DocumentBuilderFactory
                    .newInstance();
            factory.setNamespaceAware(true);
            final DocumentBuilder builder = factory.newDocumentBuilder();
            this.doc = builder.newDocument();
            this.doc.appendChild(createXMLNode(rootNode));
            addConfigNamespace();

            final TransformerFactory trFact = TransformerFactory.newInstance();
            final Transformer trans = trFact.newTransformer();
            trans.setOutputProperty(OutputKeys.INDENT, "yes");

            final DOMSource src = new DOMSource(this.doc);

            final StreamResult xmlFile = new StreamResult(new File(path));

            trans.transform(src, xmlFile);

        }
        catch (final TransformerConfigurationException e)
        {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (final TransformerException e)
        {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }
}
