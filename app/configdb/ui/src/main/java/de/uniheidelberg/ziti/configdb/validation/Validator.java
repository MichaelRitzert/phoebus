package de.uniheidelberg.ziti.configdb.validation;

import java.util.LinkedList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.validation.ITreeValidator.ValidationMessage;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

public class Validator
{
    private final static Logger log = Logger
            .getLogger(Validator.class.getName());

    List<ValidationMessage> allMessages;

    private boolean evaluate(final ConfigurationTree tree)
    {
        boolean allExecutedOK = true;
        for (final var validator : TreeValidators.getValidators())
        {
            log.log(Level.FINE, "Running validator ''{0}'' ({1}).", //$NON-NLS-1$
                    new Object[] { validator.getDescription(),
                            validator.getClass().getName() });
            allExecutedOK &= executeExtension(validator, tree);
        }
        return allExecutedOK;
    }

    private boolean executeExtension(final ITreeValidator validator,
            final ConfigurationTree tree)
    {
        try
        {
            this.allMessages.addAll(validator.validate(tree));
        }
        catch (Exception e)
        {
            log.log(Level.WARNING, Messages.Validator_ClientException);
            return false;
        }
        return true;
    }

    public boolean runAll(final ConfigurationTree tree)
    {
        this.allMessages = new LinkedList<>();
        final boolean allExecutedOK = evaluate(tree);
        if (!this.allMessages.isEmpty())
        {
            Alert alert = new Alert(AlertType.ERROR);
            alert.setTitle("Validation Errors");
            alert.setContentText(
                    this.allMessages.stream().map(ValidationMessage::getText)
                            .collect(Collectors.joining("\n")));
            alert.show();
        }
        // error in execution of a plugin also prevents the commit
        return this.allMessages.isEmpty() && allExecutedOK;
    }
}
