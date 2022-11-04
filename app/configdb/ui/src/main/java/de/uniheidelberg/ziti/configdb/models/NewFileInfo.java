package de.uniheidelberg.ziti.configdb.models;

import java.util.Optional;

public class NewFileInfo
{
    private Optional<String> description;
    private Optional<String> newFileName;
    private boolean newFileRequested;

    public NewFileInfo(boolean newFileRequested, String newFileName,
            String description)
    {
        if (newFileRequested)
        {
            this.newFileName = Optional.of(newFileName);
            this.description = Optional.of(description);
        }
        else
        {
            this.newFileName = Optional.empty();
            this.description = Optional.empty();
        }
    }

    public Optional<String> getDescription()
    {
        return this.description;
    }

    public Optional<String> getNewFileName()
    {
        return this.newFileName;
    }

    public boolean isNewFileRequested()
    {
        return this.newFileRequested;
    }
}
