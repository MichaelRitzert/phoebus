package de.uniheidelberg.ziti.configdb.validation;

import static de.uniheidelberg.ziti.configdb.ConfigDBApp.logger;

import java.util.HashSet;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.logging.Level;

@SuppressWarnings("nls")
public class TreeValidators
{
    private static final Set<ITreeValidator> validators = new HashSet<>();

    static
    {
        logger.log(Level.CONFIG, "Detecting ConfigDB validators.");
        try
        {
            for (ITreeValidator validator : ServiceLoader
                    .load(ITreeValidator.class))
            {
                logger.log(Level.CONFIG, "ITreeValidator '"
                        + validator.getDescription() + "' found.");
                validators.add(validator);
            }
        }
        catch (Throwable ex)
        {
            logger.log(Level.SEVERE, "Cannot locate Validators", ex);
        }
    }

    /** Prevent instantiation */
    private TreeValidators()
    {
    }

    public static final Set<ITreeValidator> getValidators()
    {
        return TreeValidators.validators;
    }
}
