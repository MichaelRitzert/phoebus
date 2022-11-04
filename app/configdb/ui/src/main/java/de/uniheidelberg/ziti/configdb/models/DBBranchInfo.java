package de.uniheidelberg.ziti.configdb.models;

public class DBBranchInfo implements Cloneable
{
    /**
     * Magic ID used to mark a non-existing branch.
     *
     * @since models version 0.1.5
     */
    final static public long NULL_BRANCH = -1;

    private long branchId;
    private String branchName;
    private DBFileInfo file;

    public DBBranchInfo()
    {
        this.file = new DBFileInfo();
        this.branchId = NULL_BRANCH;
    }

    public DBBranchInfo(final DBFileInfo file, final long branchId,
            final String branchName)
    {
        this.file = file;
        this.branchId = branchId;
        this.branchName = branchName;
    }

    @Override
    public Object clone() throws CloneNotSupportedException
    {
        final DBBranchInfo other = (DBBranchInfo) super.clone();
        other.file = (DBFileInfo) this.file.clone();
        return other;
    }

    public long getBranchId()
    {
        return this.branchId;
    }

    public String getBranchName()
    {
        return this.branchName;
    }

    public DBFileInfo getFile()
    {
        return this.file;
    }

    public void setBranchId(long branchId)
    {
        this.branchId = branchId;
    }

    public void setBranchName(String branchName)
    {
        this.branchName = branchName;
    }

    public void setFile(DBFileInfo file)
    {
        this.file = file;
    }
}
