package de.uniheidelberg.ziti.configdb.models;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import javax.xml.parsers.ParserConfigurationException;

import org.xml.sax.SAXException;

import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.io.DBWriter;
import de.uniheidelberg.ziti.configdb.io.XMLReader;
import de.uniheidelberg.ziti.configdb.io.XMLWriter;

public class LoadedConfiguration
{
    private static LoadedConfiguration instance = null;

    public static synchronized LoadedConfiguration getInstance()
    {
        if (instance == null)
        {
            instance = new LoadedConfiguration();
        }

        return instance;
    }

    private final List<ConfigurationChangeListener> listeners;
    private ConfigurationTree currentTree = null;

    private DBCommitInfo currentCommit = null;

    private LoadedConfiguration()
    {
        this.listeners = new LinkedList<>();
    }

    public void addListener(ConfigurationChangeListener listener)
    {
        this.listeners.add(listener);
    }

    public DBCommitInfo getCurrentCommit()
    {
        return this.currentCommit;
    }

    public ConfigurationTree getCurrentTree()
    {
        return this.currentTree;
    }

    public void loadFromDatabase(final DBCommitInfo commit) throws Exception
    {
        try (DBReader dbr = new DBReader())
        {
            final NodeData root = dbr.read(commit);
            if (null == root)
            {
                return;
            }
            final ConfigurationTree tree = new ConfigurationTree(root);
            setData(tree, commit);
        }
    }

    public void loadFromXML(final String filename) throws Exception
    {
        final XMLReader prim = new XMLReader();
        NodeData rootNode = null;
        try
        {
            rootNode = prim.read(filename);
        }
        catch (ParserConfigurationException | SAXException | IOException e)
        {
            throw new Exception(e.getMessage());
        }

        final ConfigurationTree tree = new ConfigurationTree(rootNode);
        setData(tree, null);
    }

    public void removeListener(ConfigurationChangeListener listener)
    {
        this.listeners.remove(listener);
    }

    /**
     * Replace the current configuration with a new one.
     *
     * @param newTree
     *            The new configuration tree.
     */
    public void replaceDocument(final ConfigurationTree newTree)
    {
        setData(newTree, null);
    }

    // return type changed in models version 0.3.0.
    public long saveToDatabase(final String commitText,
            final NewFileInfo newFileInfo, final Optional<String> newBranchName)
            throws Exception
    {
        try (DBWriter dbw = new DBWriter(this.currentTree, this.currentCommit))
        {
            if (newFileInfo.isNewFileRequested())
            {
                dbw.startFile(newFileInfo.getNewFileName().get(),
                        newFileInfo.getDescription().get());
            }
            if (newBranchName.isPresent())
            {
                dbw.startBranch(newBranchName.get());
            }
            this.currentCommit = dbw.saveToDb(commitText);
            return this.currentCommit.getId();
        }
        catch (SQLException e)
        {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (Exception e)
        {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return DBFileInfo.NULL_FILE;
    }

    public void saveToXML(final String filename) throws Exception
    {
        // all CData content is required in the XML.
        visit(new LoadCDataVisitor());
        try
        {
            final XMLWriter prim = new XMLWriter();
            prim.saveToXml(this.currentTree.rootNode(), filename);
        }
        catch (final RuntimeException e)
        {
            throw new Exception(e.getMessage());
        }
    }

    private void sendNotifies()
    {
        for (final ConfigurationChangeListener listener : this.listeners)
        {
            listener.treeChanged();
        }
    }

    private void setData(ConfigurationTree tree, DBCommitInfo commit)
    {
        this.currentTree = tree;
        this.currentCommit = commit;
        sendNotifies();
    }

    /** @since 0.1.7 */
    public boolean visit(LeafVisitor v)
    {
        return visit(v, null);
    }

    /** @since 0.2.0 */
    public boolean visit(LeafVisitor v, Object userData)
    {
        return this.currentTree.rootNode().acceptVisitor(v, userData);
    }
}
