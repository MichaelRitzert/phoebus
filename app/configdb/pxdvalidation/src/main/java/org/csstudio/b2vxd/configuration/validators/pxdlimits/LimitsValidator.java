package org.csstudio.b2vxd.configuration.validators.pxdlimits;

import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LeafVisitor;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator;

public class LimitsValidator implements ITreeValidator, LeafVisitor
{
    static
    {

    }

    private abstract class AbsoluteLimit
    {
        protected String PVPattern;

        public AbsoluteLimit()
        {
        }

        public boolean appliesTo(final LeafData d)
        {
            final String completeName = d.getPVName();
            return Pattern.matches(this.PVPattern, completeName);
        }

        protected abstract boolean do_execute(LeafData d,
                List<ValidationMessage> msg);

        /** @return false if a problem is found. */
        public boolean execute(final LeafData d, List<ValidationMessage> msg)
        {
            if (!this.appliesTo(d)) return true;
            return do_execute(d, msg);
        }
    }

    private class AbsoluteLimitDouble extends AbsoluteLimit
    {
        private double min;

        private double max;

        public AbsoluteLimitDouble(Node n)
        {
            super();
            if (!(n instanceof Element)) throw new RuntimeException(
                    "Invalid XML format: wrong limit element.");
            final Element e = (Element) n;
            this.min = Double.NaN;
            this.max = Double.NaN;

            NodeList pNodes = e.getElementsByTagName("PVPattern"); //$NON-NLS-1$
            if (1 == pNodes.getLength())
                this.PVPattern = pNodes.item(0).getTextContent();
            else
                throw new RuntimeException(
                        "Invalid XML format: not exactly one PVPattern node below limit node.");

            NodeList minNodes = e.getElementsByTagName("min"); //$NON-NLS-1$
            if (1 == minNodes.getLength())
                this.min = Double
                        .parseDouble(minNodes.item(0).getTextContent());
            else if (1 < minNodes.getLength())
                throw new RuntimeException(String.format(
                        "Invalid XML format: more than one min node below limit node (%s).",
                        this.PVPattern));

            NodeList maxNodes = e.getElementsByTagName("max"); //$NON-NLS-1$
            if (1 == maxNodes.getLength())
                // exception simply propagates
                this.max = Double
                        .parseDouble(maxNodes.item(0).getTextContent());
            else if (1 < maxNodes.getLength())
                throw new RuntimeException(String.format(
                        "Invalid XML format: more than one max node below limit node (%s).",
                        this.PVPattern));

            if (Double.isNaN(this.min) && Double.isNaN(this.max))
                throw new RuntimeException(String.format(
                        "Invalid XML format: at least one of min or max has to be defined (%s).",
                        this.PVPattern));

            if (this.min > this.max) throw new RuntimeException(String.format(
                    "Invalid XML format: min > max (%s).", this.PVPattern));
        }

        /** run the check. */
        @Override
        protected boolean do_execute(final LeafData d,
                List<ValidationMessage> msg)
        {
            if (!(d instanceof DoubleLeafData))
            {
                msg.add(new ValidationMessage(d, String
                        .format("PV %s should be double.", d.getPVName())));
                return false;
            }
            double value = ((DoubleLeafData) d).getValue();
            LOGGER.finer(String.format("Applying %s to %s (%g)", this,
                    d.getPVName(), value));
            // NaN compares false, so we need not explicitly check for it.
            if (value < this.min)
            {
                msg.add(new ValidationMessage(d,
                        String.format("PV %s (%g) is below hardware limit %g.",
                                d.getPVName(), value, this.min)));
                return false;
            }
            if (value > this.max)
            {
                msg.add(new ValidationMessage(d,
                        String.format("PV %s (%g) is above hardware limit %g.",
                                d.getPVName(), value, this.max)));
                return false;
            }
            return true;
        }

        @SuppressWarnings("nls")
        @Override
        public String toString()
        {
            return String.format("Absolute limit (double): %g <= %s <= %g",
                    this.min, this.PVPattern, this.max);

        }
    }

    private class AbsoluteLimitInteger extends AbsoluteLimit
    {
        private long min;
        private boolean minDefined;

        private long max;
        private boolean maxDefined;

        public AbsoluteLimitInteger(Node n)
        {
            super();
            if (!(n instanceof Element)) throw new RuntimeException(
                    "Invalid XML format: wrong limit element.");
            final Element e = (Element) n;
            this.minDefined = false;
            this.maxDefined = false;

            NodeList pNodes = e.getElementsByTagName("PVPattern"); //$NON-NLS-1$
            if (1 == pNodes.getLength())
                this.PVPattern = pNodes.item(0).getTextContent();
            else
                throw new RuntimeException(
                        "Invalid XML format: not exactly one PVPattern node below limit node.");

            NodeList minNodes = e.getElementsByTagName("min"); //$NON-NLS-1$
            if (1 == minNodes.getLength())
            {
                this.min = Long.parseLong(minNodes.item(0).getTextContent());
                this.minDefined = true;
            }
            else if (1 < minNodes.getLength())
                throw new RuntimeException(String.format(
                        "Invalid XML format: more than one min node below limit node (%s).",
                        this.PVPattern));

            NodeList maxNodes = e.getElementsByTagName("max"); //$NON-NLS-1$
            if (1 == maxNodes.getLength())
            {
                // exception simply propagates
                this.max = Long.parseLong(maxNodes.item(0).getTextContent());
                this.maxDefined = true;
            }
            else if (1 < maxNodes.getLength())
                throw new RuntimeException(String.format(
                        "Invalid XML format: more than one max node below limit node (%s).",
                        this.PVPattern));

            if (!this.minDefined && !this.maxDefined)
                throw new RuntimeException(String.format(
                        "Invalid XML format: at least one of min or max has to be defined (%s).",
                        this.PVPattern));

            if (this.min > this.max) throw new RuntimeException(String.format(
                    "Invalid XML format: min > max (%s).", this.PVPattern));
        }

        /** run the check. */
        @Override
        protected boolean do_execute(final LeafData d,
                List<ValidationMessage> msg)
        {
            if (!(d instanceof IntegerLeafData))
            {
                msg.add(new ValidationMessage(d, String
                        .format("PV %s should be integer.", d.getPVName())));
                return false;
            }
            long value = ((IntegerLeafData) d).getValue();
            LOGGER.finer(String.format("Applying %s to %s (%d)", this,
                    d.getPVName(), value));
            if (this.minDefined && value < this.min)
            {
                msg.add(new ValidationMessage(d,
                        String.format("PV %s (%d) is below hardware limit %d.",
                                d.getPVName(), value, this.min)));
                return false;
            }
            if (this.maxDefined && value > this.max)
            {
                msg.add(new ValidationMessage(d,
                        String.format("PV %s (%d) is above hardware limit %d.",
                                d.getPVName(), value, this.max)));
                return false;
            }
            return true;
        }

        @SuppressWarnings("nls")
        @Override
        public String toString()
        {
            return String.format("Absolute limit (integer): %d <= %s <= %d",
                    this.min, this.PVPattern, this.max);

        }
    }

    static final Logger LOGGER = Logger
            .getLogger(LimitsValidator.class.getName());
    protected final static String TYPE_DOUBLE = "double"; //$NON-NLS-1$

    protected final static String TYPE_INTEGER = "int"; //$NON-NLS-1$

    private List<AbsoluteLimit> absoluteLimits;
    private List<AccumulatedLimit> accumulatedLimits;

    /** Key is the prefix. */
    private Map<String, List<ActiveAccumulatedLimit>> activeAccumulatedLimits;

    public LimitsValidator()
    {
        this.activeAccumulatedLimits = new HashMap<>();
    }

    protected void loadConfig() throws Exception
    {
        final URL url = LimitsValidator.class
                .getResource("/pxdlimits/PSLimits.xml");
        LOGGER.fine(String.format("Loading limit definitions from %s.", //$NON-NLS-1$
                url.toExternalForm()));
        try (InputStream inputStream = url.openConnection().getInputStream())
        {
            DocumentBuilderFactory factory = DocumentBuilderFactory
                    .newInstance();
            factory.setNamespaceAware(true);
            final DocumentBuilder builder = factory.newDocumentBuilder();
            final Document doc = builder.parse(inputStream);

            final XPath xpath = XPathFactory.newInstance().newXPath();
            final XPathExpression expr = xpath
                    .compile("/limits/absolute_limits/limit"); //$NON-NLS-1$
            final NodeList limits = (NodeList) expr.evaluate(doc,
                    XPathConstants.NODESET);
            for (int i = 0; i < limits.getLength(); ++i)
            {
                // extract the information for one limit definition
                final Node limit = limits.item(i);
                this.absoluteLimits.add(parseLimit(limit));
            }

            final XPathExpression exprAcc = xpath
                    .compile("/limits/accumulated_limits/limit");
            final NodeList limitsAcc = (NodeList) exprAcc.evaluate(doc,
                    XPathConstants.NODESET);
            for (int i = 0; i < limitsAcc.getLength(); ++i)
            {
                final Node limit = limitsAcc.item(i);
                this.accumulatedLimits.add(new AccumulatedLimit(limit));
            }
        }
        LOGGER.config(
                String.format("Loaded %d absolute limit definitions from %s.", //$NON-NLS-1$
                        this.absoluteLimits.size(), url.toExternalForm()));
        LOGGER.config(String.format(
                "Loaded %d accumulating limit definitions from %s.", //$NON-NLS-1$
                this.accumulatedLimits.size(), url.toExternalForm()));
    }

    public AbsoluteLimit parseLimit(final Node limit)
    {
        final Node typeNode = limit.getAttributes().getNamedItem("type"); //$NON-NLS-1$
        final String type = (null == typeNode) ? TYPE_DOUBLE
                : typeNode.getNodeValue();
        switch (type)
        {
        case TYPE_DOUBLE:
            return new AbsoluteLimitDouble(limit);
        case TYPE_INTEGER:
            return new AbsoluteLimitInteger(limit);
        default:
            throw new RuntimeException(
                    String.format("Unknown node type %s.", type));
        }
    }

    @Override
    public List<ValidationMessage> validate(ConfigurationTree tree)
    {
        List<ValidationMessage> ret = new LinkedList<>();
        // handle everything in here so that we can report internal errors.
        this.absoluteLimits = new LinkedList<>();
        this.accumulatedLimits = new LinkedList<>();

        try
        {
            loadConfig();
        }
        catch (Exception e)
        {
            LOGGER.severe(e.getMessage());
            e.printStackTrace();
            ret.add(new ValidationMessage(null,
                    "Internal error in LimitsValidator: " + e.getMessage()));
        }

        tree.rootNode().acceptVisitor(this, ret);

        // TODO: warn about still active AccumulatedLimits.
        return ret;
    }

    @Override
    public boolean visit(LeafData d, Object userData)
    {
        @SuppressWarnings("unchecked")
        List<ValidationMessage> result = (List<ValidationMessage>) userData;
        for (AbsoluteLimit limit : this.absoluteLimits)
        {
            limit.execute(d, result);
        }

        for (AccumulatedLimit limit : this.accumulatedLimits)
        {
            final String prefix = limit.appliesTo(d.getPVName());
            if (null != prefix)
            {
                // we now know that the limit applies.
                // now check if it has been opened by earlier PVs.
                ActiveAccumulatedLimit handler = null;
                List<ActiveAccumulatedLimit> active = this.activeAccumulatedLimits
                        .get(prefix);
                if (null != active)
                {
                    for (ActiveAccumulatedLimit l : active)
                    {
                        if (l.isInstanceOf(limit))
                        {
                            handler = l;
                            break;
                        }
                    }
                }
                if (null == handler)
                {
                    handler = new ActiveAccumulatedLimit(limit, prefix);
                    if (null == active)
                    {
                        active = new LinkedList<>();
                        this.activeAccumulatedLimits.put(prefix, active);
                    }
                    active.add(handler);
                }
                if (handler.handlePV(d, result))
                {
                    handler.compare(result);
                    // no longer active => remove it from the list
                    active.remove(handler);
                }
            }
        }
        return true;
    }

    @Override
    public String getDescription()
    {
        return "Check against PXD hardware limts";
    }
}
