package de.uniheidelberg.ziti.configdb.models;

import java.sql.Timestamp;

/** @since models version 0.1.6 */
public class NodeHistoryEntry
{
    /* node */
    public long nodeId;
    public long predecessorId;
    public String nodeName;
    public boolean has_float;
    public double float_value;
    public boolean has_int;
    public long int_value;
    public boolean has_text;
    public String text_value;

    /* commit */
    public long commitId;
    public String commitComment;
    public Timestamp commitTime;
    public String commitUser;

    /* branch */
    public String branchName;

    /* file */
    public String fileName;

    public String value()
    {
        if (this.has_float)
        {
            return String.valueOf(this.float_value);
        }
        else if (this.has_int)
        {
            return String.valueOf(this.int_value);
        }
        else
        {
            return this.text_value;
        }
    }
}
