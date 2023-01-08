package de.uniheidelberg.ziti.configdb.io;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.commons.compress.compressors.CompressorInputStream;
import org.apache.commons.compress.compressors.CompressorStreamFactory;

//import org.apache.commons.compress.compressors.CompressorInputStream;
//import org.apache.commons.compress.compressors.CompressorStreamFactory;

import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.DBBranchHistory;
import de.uniheidelberg.ziti.configdb.models.DBBranchInfo;
import de.uniheidelberg.ziti.configdb.models.DBCommitInfo;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.NodeHistoryEntry;
import de.uniheidelberg.ziti.configdb.models.StringLeafData;

public class DBReader implements AutoCloseable
{
    private static final Logger LOGGER = Logger
            .getLogger(DBReader.class.getName());

    static final int CDATA_CONVERSION_BZIP2 = 1;
    private Connection con;

    private final Map<Long, NodeData> idToNodeMap;
    private NodeData rootNode;

    public DBReader() throws Exception
    {
        this.idToNodeMap = new HashMap<>();
        // this is the database *reader*…
        this.con = DBFactory.establishConnection(true /* read only */);
    }

    private void buildNode(ResultSet rows) throws SQLException
    {
        final long id = rows.getLong(1);
        final String attributeName = rows.getString("attrib_name"); //$NON-NLS-1$
        final boolean attributeNameNull = rows.wasNull();

        NodeData node = this.idToNodeMap.get(id);
        if (node == null)
        {
            final String name = rows.getString("name"); //$NON-NLS-1$
            final double floatValue = rows.getDouble("float_value"); //$NON-NLS-1$
            final boolean floatValueNull = rows.wasNull();
            final long intValue = rows.getLong("int_value"); //$NON-NLS-1$
            final boolean intValueNull = rows.wasNull();
            final String textValue = rows.getString("text_value"); //$NON-NLS-1$
            final boolean textValueNull = rows.wasNull();
            final int cdataValue = rows.getInt("cdata_id"); //$NON-NLS-1$
            final boolean cdataValueNull = rows.wasNull();

            int valuesReceived = 0;
            if (!floatValueNull)
            {
                ++valuesReceived;
            }
            if (!intValueNull)
            {
                ++valuesReceived;
            }
            if (!textValueNull)
            {
                ++valuesReceived;
            }
            if (!cdataValueNull)
            {
                ++valuesReceived;
            }
            final boolean isLeaf = (valuesReceived == 1);
            if (valuesReceived > 1)
            {
                throw new RuntimeException(
                        "Invalid data from database for node " + id);
            }
            final long parentId = rows.getLong("parent"); //$NON-NLS-1$
            final boolean parentNull = rows.wasNull();
            NodeData parent = null;
            if (!parentNull)
            {
                final NodeData linkedNode = this.idToNodeMap.get(parentId);
                if (linkedNode == null)
                {
                    throw new RuntimeException("Internal error in buildNode");
                }
                final long linkType = rows.getLong("linktype"); //$NON-NLS-1$
                if (rows.wasNull() || (linkType != 1))
                {
                    throw new RuntimeException("linktype must be 1");
                }
                parent = linkedNode;
            }

            if (isLeaf)
            {
                if (parent == null)
                {
                    throw new RuntimeException("Internal error in buildNode");
                }
                if (!floatValueNull)
                {
                    node = new DoubleLeafData(parent, name, floatValue);
                }
                else if (!intValueNull)
                {
                    node = new IntegerLeafData(parent, name, intValue);
                }
                else if (!textValueNull)
                {
                    node = new StringLeafData(parent, name, textValue);
                }
                else if (!cdataValueNull)
                {
                    node = new CDataLeafData(parent, name, cdataValue,
                            rows.getLong("cdata_size")); //$NON-NLS-1$
                }
                else
                {
                    throw new RuntimeException("Internal error in buildNode");
                }
            }
            else
            {
                node = new NodeData(parent, name);
                if (parentNull)
                {
                    if (this.idToNodeMap.size() != 0)
                    {
                        throw new RuntimeException(
                                "Internal error in buildNode");
                    }
                    this.rootNode = node;
                }
            }
            node.setId(id);
            node.setInitMode(true);
            this.idToNodeMap.put(id, node);
        }
        else
        { // new attribute is added
            if (attributeNameNull)
            {
                throw new RuntimeException("Internal error in buildNode");
            }
        }

        if (!attributeNameNull)
        {
            final String attributeValue = rows.getString("attrib_value"); //$NON-NLS-1$
            node.addAttribute(attributeName, attributeValue);
        }
    }

    @Override
    public void close() throws IOException
    {
        if (null != this.con)
        {
            try
            {
                this.con.close();
            }
            catch (SQLException e)
            {
                // nothing more to do, here.
                e.printStackTrace();
            }
        }
        this.con = null;
    }

    public void getCData(long id, int size, byte[] b) throws Exception
    {
        if (b.length != size)
        {
            throw new Exception("Array has wrong length.");
        }
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "SELECT data, conversion FROM cdata_t WHERE id=?"))
        {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery())
            {
                if (!rs.next())
                {
                    throw new Exception("CData " + id + " not found");
                }
                int read;
                final int conversion = rs.getInt("conversion");
                try (InputStream stream = rs.getBinaryStream("data"))
                {

                    if (0 == conversion)
                    {
                        read = stream.read(b, 0, size);
                    }
                    else if (CDATA_CONVERSION_BZIP2 == conversion)
                    {
                        try (CompressorInputStream unzipped = new CompressorStreamFactory()
                                .createCompressorInputStream(
                                        CompressorStreamFactory.BZIP2, stream);)
                        {
                            read = unzipped.read(b, 0, size);
                        }
                    }
                    else
                    {
                        throw new Exception("unsupported conversion");
                    }
                    if (read != size)
                    {
                        throw new Exception("wrong size of data read");
                    }
                }
            }
        }
    }

    public DBCommitInfo getCommitInfo(final long commitId) throws Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "SELECT c.id AS commitid, c.comment, c.rootnodeid, c.datetime, "
                        + "c.remoteuser, b.id AS branchid, b.name AS branchname, "
                        + " f.id AS fileid, f.name AS filename, f.description "
                        + "FROM commit_t c JOIN branch_t b ON b.id=c.branchid "
                        + "JOIN file_t f ON b.fileid=f.id WHERE c.id=?"))
        {
            stmt.setLong(1, commitId);
            try (ResultSet rs = stmt.executeQuery())
            {
                if (!rs.next())
                {
                    return null;
                }
                final DBCommitInfo ret = new DBCommitInfo();
                ret.setComment(rs.getString("comment")); //$NON-NLS-1$
                ret.setId(rs.getLong("commitid")); //$NON-NLS-1$
                ret.setRemoteUser(rs.getString("remoteuser")); // $NON-NLS-1$
                ret.setRootNodeId(rs.getLong("rootnodeid")); //$NON-NLS-1$
                ret.setTimestamp(rs.getTimestamp("datetime")); //$NON-NLS-1$
                ret.getBranch().setBranchId(rs.getLong("branchid")); //$NON-NLS-1$
                ret.getBranch().setBranchName(rs.getString("branchname")); //$NON-NLS-1$
                ret.getBranch().getFile()
                        .setDescription(rs.getString("description")); //$NON-NLS-1$
                ret.getBranch().getFile().setFileId(rs.getInt("fileid")); //$NON-NLS-1$
                ret.getBranch().getFile().setFileName(rs.getString("filename")); //$NON-NLS-1$
                this.con.commit();
                return ret;
            }
        }
    }

    public List<DBFileInfo> getFileListing(final String pattern)
            throws Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "SELECT name, id, description FROM file_t WHERE name LIKE ? "
                        + "ORDER BY name"))
        {
            stmt.setString(1, pattern);
            try (ResultSet rs = stmt.executeQuery())
            {
                final List<DBFileInfo> list = new ArrayList<>();
                while (rs.next())
                {
                    list.add(new DBFileInfo(rs.getInt("id"), //$NON-NLS-1$
                            rs.getString("name"), //$NON-NLS-1$
                            rs.getString("description"))); //$NON-NLS-1$
                }
                this.con.commit();
                return list;
            }
        }
    }

    /**
     * Return the commit history of a leave node.
     *
     * @param leafId
     *            The id of the leaf in the database.
     * @return The history of the node. The latest commit is first.
     * @throws Exception
     * @since io version 0.1.2
     */
    @SuppressWarnings("nls")
    public List<NodeHistoryEntry> getLeafHistory(final long leafId)
            throws Exception
    {
        try (PreparedStatement stmt = this.con.prepareStatement(
                "WITH RECURSIVE root(id, name, commitid, predecessor, float_value, int_value, text_value) "
                        + "AS ("
                        + "SELECT id, name, commitid, predecessor, float_value, int_value, text_value "
                        + "FROM node_t WHERE id=? " + "UNION "
                        + "SELECT pre.id, pre.name, pre.commitid, pre.predecessor, pre.float_value, pre.int_value, pre.text_value "
                        + "FROM node_t pre, root r WHERE pre.id = r.predecessor "
                        + ") "
                        + "SELECT root.id AS nodeid, root.name AS nodename, root.float_value AS float_value, root.int_value AS int_value, root.text_value AS text_value, root.commitid AS commitid, root.predecessor AS predecessor, "
                        + "c.comment AS commitcomment, c.datetime AS committime, c.remoteuser AS commituser, "
                        + "b.name AS branchname, " + "f.name AS filename "
                        + "FROM root "
                        + "JOIN commit_t c ON root.commitid = c.id "
                        + "JOIN branch_t b ON c.branchid = b.id "
                        + "JOIN file_t f ON b.fileid = f.id "
                        + "ORDER by c.datetime DESC"))
        {
            stmt.setLong(1, leafId);
            try (ResultSet rs = stmt.executeQuery())
            {
                final LinkedList<NodeHistoryEntry> ret = new LinkedList<>();
                long idExpected = leafId;
                while (rs.next())
                {
                    final NodeHistoryEntry nhe = new NodeHistoryEntry();
                    nhe.nodeId = rs.getLong("nodeid");
                    // verify the correct order
                    if (nhe.nodeId != idExpected)
                    {
                        throw new RuntimeException(
                                "Internal error in getLeafHistory");
                    }
                    nhe.predecessorId = rs.getLong("predecessor");
                    idExpected = nhe.predecessorId;
                    if (rs.wasNull())
                    {
                        nhe.predecessorId = NodeData.NULL_NODE;
                    }
                    nhe.nodeName = rs.getString("nodename");
                    nhe.float_value = rs.getDouble("float_value");
                    nhe.has_float = !rs.wasNull();
                    nhe.int_value = rs.getLong("int_value");
                    nhe.has_int = !rs.wasNull();
                    nhe.text_value = rs.getString("text_value");
                    nhe.has_text = !rs.wasNull();

                    nhe.commitId = rs.getLong("commitid");
                    nhe.commitComment = rs.getString("commitcomment");
                    nhe.commitTime = rs.getTimestamp("committime");
                    nhe.commitUser = rs.getString("commituser");

                    nhe.branchName = rs.getString("branchname");

                    nhe.fileName = rs.getString("filename");
                    ret.addLast(nhe);
                }
                this.con.commit();
                return ret;
            }
        }
    }

    public Map<String, DBBranchHistory> getRevisions(final DBFileInfo file,
            final String pattern) throws Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "SELECT c.comment, c.datetime, c.id as commitid, c.rootnodeid, "
                        + "b.name, b.id as branchid " + "FROM commit_t c "
                        + "JOIN branch_t b ON c.branchid = b.id "
                        + "WHERE b.name LIKE ? AND b.fileid=? "
                        + "ORDER BY b.name, c.datetime DESC"))
        {
            stmt.setString(1, pattern);
            stmt.setInt(2, file.getFileId());
            try (ResultSet rs = stmt.executeQuery())
            {
                final Map<String, DBBranchHistory> revs = new TreeMap<>();
                DBBranchInfo currentBranch = null;
                DBBranchHistory currentHistory = null;
                while (rs.next())
                {
                    final long branchId = rs.getLong("branchid"); //$NON-NLS-1$
                    final String branchName = rs.getString("name"); //$NON-NLS-1$
                    final long commitId = rs.getLong("commitid"); //$NON-NLS-1$
                    final String comment = rs.getString("comment"); //$NON-NLS-1$
                    final Timestamp time = rs.getTimestamp("datetime"); //$NON-NLS-1$
                    final long rootNodeId = rs.getLong("rootnodeid"); //$NON-NLS-1$

                    if ((null == currentBranch)
                            || (branchId != currentBranch.getBranchId()))
                    {
                        currentBranch = new DBBranchInfo(file, branchId,
                                branchName);
                        currentHistory = new DBBranchHistory(currentBranch);
                        revs.put(branchName, currentHistory);
                    }
                    final DBCommitInfo commit = new DBCommitInfo(currentBranch,
                            commitId, comment, time, rootNodeId);
                    currentHistory.addCommit(commit);
                }
                this.con.commit();
                return revs;
            }
        }
    }

    public NodeData read(final DBCommitInfo commit) throws Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "WITH RECURSIVE root(id, name, parent, linktype, float_value, int_value, text_value, cdata_id, cdata_size, commitid, level) AS ("
                        + "SELECT id, name, NULL::BIGINT, NULL::INT, float_value, int_value, text_value, cdata_id, cdata_size, commitid, 1 AS level FROM node_t WHERE id=? "
                        + "UNION "
                        + "SELECT c.id, c.name, t.nodeid_parent, t.type, c.float_value, c.int_value, c.text_value, c.cdata_id, c.cdata_size, c.commitid, r.level+1 "
                        + "FROM link_t t, node_t c, root r "
                        + "WHERE t.nodeid_parent = r.id AND t.nodeid = c.id "
                        + ") SELECT root.id, root.name, parent, linktype, float_value, int_value, text_value, cdata_id, cdata_size, attrib_t.name AS attrib_name, attrib_t.value AS attrib_value, commitid FROM root "
                        + "LEFT JOIN attrib_t on attrib_t.nodeid = root.id "
                        + "ORDER BY level"))
        {
            stmt.setLong(1, commit.getRootNodeId());
            try (ResultSet rows = stmt.executeQuery())
            {
                final DocumentBuilderFactory factory = DocumentBuilderFactory
                        .newInstance();
                factory.setNamespaceAware(true);
                while (rows.next())
                {
                    buildNode(rows);
                }
                this.idToNodeMap.clear();
                this.con.commit();
                this.rootNode.setInitMode(false);
                LOGGER.info(String.format("Loaded commit %d.", commit.getId()));
                return this.rootNode;
            }
        }
    }
}
