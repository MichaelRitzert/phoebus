package de.uniheidelberg.ziti.configdb.pvvalidation;

import java.util.LinkedList;
import java.util.List;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator;

public class EmptyNodeValidator implements ITreeValidator
{
    List<ValidationMessage> messages;

    public EmptyNodeValidator()
    {
        // TODO Auto-generated constructor stub
    }

    @Override
    public List<ValidationMessage> validate(ConfigurationTree tree)
    {
        this.messages = new LinkedList<>();
        process(tree.rootNode());
        return this.messages;
    }

    public void process(final NodeData d)
    {
        if (!d.isLeaf() && (0 == d.getNumChildren()))
        {
            this.messages.add(
                    new ValidationMessage(d, "Non-leaf without children."));
        }
        for (final NodeData c : d)
        {
            process(c);
        }
    }

    @Override
    public String getDescription()
    {
        return "Look for empty nodes.";
    }
}
