package de.uniheidelberg.ziti.configdb.models;

import java.sql.Timestamp;

public class DBCommitInfo implements Cloneable
{
    /**
     * Magic ID used to mark a non-existing commit.
     *
     * @since models version 0.1.5
     */
    final static public long NULL_COMMIT = -1;

    private DBBranchInfo branch;
    private String comment;

    private long id;

    private long rootNodeId;

    private Timestamp timestamp;

    private String remoteuser;

    public DBCommitInfo()
    {
        this.branch = new DBBranchInfo();
        this.id = NULL_COMMIT;
        this.rootNodeId = NodeData.NULL_NODE;
    }

    public DBCommitInfo(DBBranchInfo branch, long id, String comment,
            Timestamp timestamp, long rootNodeId)
    {
        this.branch = branch;
        this.id = id;
        this.comment = comment;
        this.timestamp = timestamp;
        this.rootNodeId = rootNodeId;
    }

    @Override
    public Object clone() throws CloneNotSupportedException
    {
        final DBCommitInfo other = (DBCommitInfo) super.clone();
        other.branch = (DBBranchInfo) this.branch.clone();
        return other;
    }

    public DBBranchInfo getBranch()
    {
        return this.branch;
    }

    public String getComment()
    {
        return this.comment;
    }

    public long getId()
    {
        return this.id;
    }

    public String getRemoteUser()
    {
        return this.remoteuser;
    }

    public long getRootNodeId()
    {
        return this.rootNodeId;
    }

    public Timestamp getTimestamp()
    {
        return this.timestamp;
    }

    public void setBranch(DBBranchInfo branch)
    {
        this.branch = branch;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public void setId(long id)
    {
        this.id = id;
    }

    public void setRemoteUser(String remoteuser)
    {
        this.remoteuser = remoteuser;
    }

    public void setRootNodeId(long rootNodeId)
    {
        this.rootNodeId = rootNodeId;
    }

    public void setTimestamp(Timestamp timestamp)
    {
        this.timestamp = timestamp;
    }
}
