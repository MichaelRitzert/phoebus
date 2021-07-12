package de.uniheidelberg.ziti.configdb.models;

public class LimitException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    LimitException(final String message)
    {
        super(message);
    }
}
