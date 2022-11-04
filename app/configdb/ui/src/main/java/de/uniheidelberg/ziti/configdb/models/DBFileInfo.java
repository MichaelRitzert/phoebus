package de.uniheidelberg.ziti.configdb.models;

public class DBFileInfo implements Cloneable
{
    /**
     * Magic ID used to mark a non-existing file.
     *
     * @since models version 0.1.5
     */
    final static public int NULL_FILE = -1;

    private String description;
    private int fileId;
    private String fileName;

    public DBFileInfo()
    {
        this.fileId = NULL_FILE;
    }

    public DBFileInfo(final int fileId, final String fileName,
            final String description)
    {
        this.fileId = fileId;
        this.fileName = fileName;
        this.description = description;
    }

    @Override
    public Object clone() throws CloneNotSupportedException
    {
        return super.clone();
    }

    public String getDescription()
    {
        return this.description;
    }

    public int getFileId()
    {
        return this.fileId;
    }

    public String getFileName()
    {
        return this.fileName;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public void setFileId(int fileId)
    {
        this.fileId = fileId;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }
}
