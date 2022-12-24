package org.phoebus.applications.eslog;

import org.phoebus.framework.preferences.AnnotatedPreferences;
import org.phoebus.framework.preferences.Preference;

public class EsLogPreferences
{
    @Preference static protected String es_server;
    @Preference static protected String es_index;
    @Preference static protected int es_port;
    @Preference static protected boolean es_https;

    static
    {
        AnnotatedPreferences.initialize(EsLogPreferences.class,
                "/eslog_preferences.properties");
    }
}
