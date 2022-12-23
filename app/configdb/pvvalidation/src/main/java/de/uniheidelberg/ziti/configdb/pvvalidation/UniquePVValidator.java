package de.uniheidelberg.ziti.configdb.pvvalidation;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LeafVisitor;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator;

public class UniquePVValidator implements ITreeValidator, LeafVisitor
{
    Set<String> knownPVs;
    List<ValidationMessage> messages;

    public UniquePVValidator()
    {
        // empty
    }

    @Override
    public List<ValidationMessage> validate(ConfigurationTree tree)
    {
        this.messages = new LinkedList<>();
        this.knownPVs = new HashSet<>();

        tree.rootNode().acceptVisitor(this, null);

        this.knownPVs.clear();
        return this.messages;
    }

    @Override
    public boolean visit(LeafData d, Object userData)
    {
        final String completeName = d.getPVName();
        if (!this.knownPVs.add(completeName))
        {
            this.messages.add(new ValidationMessage(d,
                    "duplicate PV name " + completeName));
        }
        return true;
    }

    @Override
    public String getDescription()
    {
        return "Check that no multiply defined PVs exist.";
    }
}
