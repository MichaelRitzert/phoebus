package de.uniheidelberg.ziti.configdb.models;

import java.util.Optional;

public class NewBranchInfo
{
    private boolean newBranchRequested;
    private Optional<String> newBranchName;

    public NewBranchInfo(boolean newBranchRequested, String newBranchName)
    {
        this.newBranchRequested = newBranchRequested;

        if (this.newBranchRequested)
        {
            this.newBranchName = Optional.of(newBranchName);
        }
        else
        {
            this.newBranchName = Optional.empty();
        }
    }

    public Optional<String> getNewBranchName()
    {
        return newBranchName;
    }

    public boolean isNewBranchRequested()
    {
        return newBranchRequested;
    }
}
