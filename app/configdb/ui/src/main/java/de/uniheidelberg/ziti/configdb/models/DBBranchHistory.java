package de.uniheidelberg.ziti.configdb.models;

import java.util.ArrayList;
import java.util.List;

public class DBBranchHistory
{
    private final DBBranchInfo branch;
    private final List<DBCommitInfo> commits;

    public DBBranchHistory(DBBranchInfo branch)
    {
        this.branch = branch;
        this.commits = new ArrayList<>();
    }

    public void addCommit(DBCommitInfo commit)
    {
        this.commits.add(commit);
    }

    public DBBranchInfo getBranch()
    {
        return this.branch;
    }

    public List<DBCommitInfo> getCommits()
    {
        return this.commits;
    }
}
