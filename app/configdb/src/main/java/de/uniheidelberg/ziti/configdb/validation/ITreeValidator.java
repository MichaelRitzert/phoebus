package de.uniheidelberg.ziti.configdb.validation;

import java.util.List;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;

public interface ITreeValidator
{

    public class ValidationMessage
    {
        public NodeData node;
        public String text;

        public ValidationMessage(final NodeData node, final String text)
        {
            this.node = node;
            this.text = text;
        }
    }

    public List<ValidationMessage> validate(final ConfigurationTree tree);
}
