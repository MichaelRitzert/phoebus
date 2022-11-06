package de.uniheidelberg.ziti.configdb.pvvalidation;

import java.util.LinkedList;
import java.util.List;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.LeafVisitor;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator;

public class ValidPVNameValidator implements ITreeValidator, LeafVisitor
{
    private final static String validNameRegEx = "[a-zA-Z0-9-_:\\[\\]<>;]+"; //$NON-NLS-1$
    List<ValidationMessage> messages;

    public ValidPVNameValidator()
    {
        // empty
    }

    @Override
    public List<ValidationMessage> validate(ConfigurationTree tree)
    {
        this.messages = new LinkedList<>();
        tree.rootNode().acceptVisitor(this, null);
        return this.messages;
    }

    @Override
    public boolean visit(LeafData d, Object userData)
    {
        final String completeName = d.getPVName();

        if (!completeName.matches(validNameRegEx))
        {
            this.messages.add(new ValidationMessage(d,
                    "Invalid character in PV name " + completeName));
        }
        if (completeName.length() > 60)
        {
            this.messages.add(new ValidationMessage(d, "PV name " + completeName
                    + " too long (max 60 characters)."));
        }
        return true;
    }

    @Override
    public String getDescription()
    {
        return "Check PV names against EPICS rules.";
    }
}
