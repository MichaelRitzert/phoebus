package de.uniheidelberg.ziti.configdb.io;

import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

//import org.apache.commons.compress.compressors.CompressorOutputStream;
//import org.apache.commons.compress.compressors.CompressorStreamFactory;

import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.DBBranchInfo;
import de.uniheidelberg.ziti.configdb.models.DBCommitInfo;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.models.StringLeafData;

public class DBWriter implements AutoCloseable
{
    private Connection con;
    private long nextNodeId = NodeData.NULL_NODE;
    private PreparedStatement insertAttributeStmt;
    private PreparedStatement insertLinkStmt;
    private PreparedStatement insertNodeStmt;
    private Stack<Long> parentIds;
    private Map<NodeData, Long> newIdMap;
    private Map<CDataLeafData, Integer> newCDataIdMap;
    private final ConfigurationTree tree;
    private long predecessorId = NodeData.NULL_NODE;
    private DBCommitInfo commit = null;
    private boolean isNewBranch = false;

    public DBWriter(final ConfigurationTree currentTree,
            final DBCommitInfo currentCommit) throws Exception
    {
        this.tree = currentTree;
        if (null == currentCommit)
        {
            this.commit = new DBCommitInfo();
        }
        else
        {
            this.predecessorId = currentCommit.getId();
            this.commit = (DBCommitInfo) currentCommit.clone();
            this.commit.setId(DBCommitInfo.NULL_COMMIT);
        }

        this.con = DBFactory.establishConnection();
    }

    @Override
    public void close()
    {
        if (null != this.con)
        {
            try
            {
                this.con.close();
            }
            catch (SQLException e)
            {
                // beyond that, just ignore it. we wanted to get rid of the
                // connection anyway.
                e.printStackTrace();
            }
        }
        this.con = null;
    }

    private long getFirstNodeId() throws Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con
                .prepareStatement("SELECT nextval('node_t_id_seq')");
                ResultSet result = stmt.executeQuery())
        {
            result.next();
            return result.getLong(1);
        }

    }

    public DBCommitInfo saveToDb(final String comment) throws Exception
    {
        if (DBBranchInfo.NULL_BRANCH == this.commit.getBranch().getBranchId())
        {
            throw new RuntimeException("Branch ID not set.");
        }
        final NodeData nd = this.tree.rootNode();
        if (!nd.isDirty())
        {
            throw new RuntimeException("Configuration is unchanged.");
        }

        startCommit(comment);

        this.nextNodeId = getFirstNodeId();

        this.insertNodeStmt = this.con.prepareStatement(
                "INSERT INTO node_t(id, name, float_value, int_value, text_value, cdata_id, cdata_size, predecessor, commitid) " //$NON-NLS-1$
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"); //$NON-NLS-1$
        this.insertLinkStmt = this.con.prepareStatement(
                "INSERT INTO link_t(nodeid, nodeid_parent, type) " //$NON-NLS-1$
                        + "VALUES (?, ?, ?)"); //$NON-NLS-1$
        this.insertAttributeStmt = this.con.prepareStatement(
                "INSERT INTO attrib_t(nodeid, name, value) VALUES (?, ?, ?)"); //$NON-NLS-1$
        this.parentIds = new Stack<>();
        this.newIdMap = new HashMap<>();
        this.newCDataIdMap = new HashMap<>();
        writeNode(nd);

        this.insertNodeStmt.executeBatch();
        this.insertAttributeStmt.executeBatch();
        this.insertLinkStmt.executeBatch();

        try (@SuppressWarnings("nls")
        PreparedStatement updateCommitStmt = this.con.prepareStatement(
                "UPDATE commit_t SET rootnodeid=? WHERE id=?"))
        {
            updateCommitStmt.setLong(1, this.commit.getRootNodeId());
            updateCommitStmt.setLong(2, this.commit.getId());
            updateCommitStmt.execute();
        }
        try (PreparedStatement updateSeqStmt = this.con
                .prepareStatement("SELECT setval('node_t_id_seq', ?, false)"))
        {
            updateSeqStmt.setLong(1, this.nextNodeId);
            updateSeqStmt.execute();
        }

        this.newIdMap.entrySet().forEach(e -> e.getKey().setId(e.getValue()));
        this.newCDataIdMap.entrySet()
                .forEach(e -> e.getKey().setCDataId(e.getValue()));

        this.con.commit();

        return this.commit;
    }

    public void startBranch(final String name) throws SQLException, Exception
    {
        if (DBFileInfo.NULL_FILE == this.commit.getBranch().getFile()
                .getFileId())
        {
            throw new RuntimeException("File ID not set."); //$NON-NLS-1$
        }
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "INSERT INTO branch_t(name, fileid) VALUES(?, ?) RETURNING id"))
        {
            stmt.setString(1, name);
            stmt.setInt(2, this.commit.getBranch().getFile().getFileId());
            try (ResultSet result = stmt.executeQuery())
            {
                result.next();
                this.commit.getBranch().setBranchId(result.getLong(1));
                this.commit.getBranch().setBranchName(name);
                this.isNewBranch = true;
            }
        }
    }

    private void startCommit(final String comment)
            throws SQLException, Exception
    {
        if (DBBranchInfo.NULL_BRANCH == this.commit.getBranch().getBranchId())
        {
            throw new RuntimeException("Branch ID not set."); //$NON-NLS-1$
        }

        // check that no other commit created a new HEAD.
        if (!this.isNewBranch)
        {
            try (@SuppressWarnings("nls")
            PreparedStatement stmt = this.con.prepareStatement(
                    "SELECT MAX(id) AS headid FROM commit_t WHERE branchid = ?"))
            {
                stmt.setLong(1, this.commit.getBranch().getBranchId());
                try (ResultSet result = stmt.executeQuery())
                {
                    result.next(); // must return 1 row
                    if (result.getLong("headid") != this.predecessorId)
                    {
                        throw new RuntimeException(
                                "Can only update branch from its head.");
                    }
                }
            }
        }

        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "INSERT INTO commit_t(comment, branchid, remoteuser, creator, predecessor) "
                        + "VALUES(?, ?, ?, ?, ?) RETURNING id, datetime"))
        {
            stmt.setString(1, comment);
            stmt.setLong(2, this.commit.getBranch().getBranchId());
            stmt.setString(3, System.getProperty("user.name")); //$NON-NLS-1$
            final var version = "phoebus beta"; // TODO
            stmt.setString(4, "configdb " + version); //$NON-NLS-1$
            if (NodeData.NULL_NODE != this.predecessorId)
            {
                stmt.setLong(5, this.predecessorId);
            }
            else
            {
                stmt.setNull(5, Types.BIGINT);
            }
            try (ResultSet result = stmt.executeQuery())
            {
                result.next();
                this.commit.setComment(comment);
                this.commit.setId(result.getLong(1));
                this.commit.setTimestamp(result.getTimestamp(2));
            }
        }
    }

    public void startFile(final String name, final String description)
            throws SQLException, Exception
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con.prepareStatement(
                "INSERT INTO file_t(name, description) VALUES(?, ?) RETURNING id"))
        {
            stmt.setString(1, name);
            stmt.setString(2, description);
            try (ResultSet result = stmt.executeQuery())
            {
                result.next();
                this.commit.getBranch().getFile().setFileId(result.getInt(1));
                this.commit.getBranch().getFile().setFileName(name);
                this.commit.getBranch().getFile().setDescription(description);
                // the old branch is not valid in the new file.
                this.commit.getBranch().setBranchId(DBBranchInfo.NULL_BRANCH);
            }
        }
    }

    private void writeAttributes(NodeData n, long nodeId) throws SQLException
    {
        final Map<String, String> attrs = n.getAttributes();
        for (Map.Entry<String, String> attr : attrs.entrySet())
        {
            this.insertAttributeStmt.setLong(1, nodeId);
            this.insertAttributeStmt.setString(2, attr.getKey());
            this.insertAttributeStmt.setString(3, attr.getValue());
            this.insertAttributeStmt.addBatch();
        }
    }

    private int writeCData(final CDataLeafData cd)
            throws Exception, SQLException
    {
        try (@SuppressWarnings("nls")
        PreparedStatement stmt = this.con
                .prepareStatement("INSERT INTO cdata_t(data, conversion) "
                        + "VALUES(?, ?) RETURNING id"))
        {

            // OutputStream stream = new OutputStream();
            // pretty arbitrary…
            if (cd.getSize() >= 1024)
            {/* TODO
                try (ByteArrayOutputStream stream = new ByteArrayOutputStream();
                        CompressorOutputStream zipped = new CompressorStreamFactory()
                                .createCompressorOutputStream(
                                        CompressorStreamFactory.BZIP2, stream))
                {
                    zipped.write(cd.get());
                    zipped.close();
                    stmt.setBytes(1, stream.toByteArray());
                    stmt.setInt(2, DBReader.CDATA_CONVERSION_BZIP2);
                }
                */
            }
            else
            {
                stmt.setBytes(1, cd.get());
                stmt.setInt(2, 0);
            }
            try (ResultSet result = stmt.executeQuery())
            {
                result.next();
                final int newId = result.getInt(1);
                this.newCDataIdMap.put(cd, newId);
                return newId;
            }
        }
    }

    private void writeNode(final NodeData nd) throws Exception, SQLException
    {
        long nodeId = nd.getId().orElseGet(() -> this.nextNodeId++);
        if (nd.isDirty())
        {
            this.newIdMap.put(nd, nodeId);
            this.insertNodeStmt.setLong(1, nodeId);
            this.insertNodeStmt.setString(2, nd.getName());
            if (nd instanceof DoubleLeafData)
            {
                this.insertNodeStmt.setDouble(3,
                        ((DoubleLeafData) nd).getValue());
            }
            else
            {
                this.insertNodeStmt.setNull(3, Types.DOUBLE);
            }
            if (nd instanceof IntegerLeafData)
            {
                this.insertNodeStmt.setLong(4,
                        ((IntegerLeafData) nd).getValue());
            }
            else
            {
                this.insertNodeStmt.setNull(4, Types.BIGINT);
            }
            if (nd instanceof StringLeafData)
            {
                this.insertNodeStmt.setString(5,
                        ((StringLeafData) nd).getValue());
            }
            else
            {
                this.insertNodeStmt.setNull(5, Types.VARCHAR);
            }
            if (nd instanceof CDataLeafData)
            {
                final CDataLeafData cd = (CDataLeafData) nd;

                if (cd.isCDataDirty())
                {
                    this.insertNodeStmt.setInt(6, writeCData(cd));
                }
                else
                {
                    this.insertNodeStmt.setInt(6, cd.getCDataId());
                }
                this.insertNodeStmt.setLong(7, cd.getSize());
            }
            else
            {
                // cdata_id
                this.insertNodeStmt.setNull(6, Types.INTEGER);
                // cdata_size
                this.insertNodeStmt.setNull(7, Types.BIGINT);
            }
            if (nd.hasPredecessor())
            {
                this.insertNodeStmt.setLong(8, nd.getPredecessor().get());
            }
            else
            {
                this.insertNodeStmt.setNull(8, Types.BIGINT);
            }
            this.insertNodeStmt.setLong(9, this.commit.getId());
            this.insertNodeStmt.addBatch();

            writeAttributes(nd, nodeId);

            this.parentIds.push(nodeId);
            for (NodeData child : nd)
            {
                writeNode(child);
            }
            this.parentIds.pop();
        }

        if (!this.parentIds.isEmpty())
        {
            this.insertLinkStmt.setLong(1, nodeId);
            this.insertLinkStmt.setLong(2, this.parentIds.peek());
            this.insertLinkStmt.setInt(3, 1); // type
            this.insertLinkStmt.addBatch();
        }
        else
        {
            this.commit.setRootNodeId(nodeId);
        }
    }
}
