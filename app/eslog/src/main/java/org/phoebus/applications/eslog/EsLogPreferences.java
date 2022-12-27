package org.phoebus.applications.eslog;

import org.phoebus.framework.preferences.AnnotatedPreferences;
import org.phoebus.framework.preferences.Preference;

public class EsLogPreferences
{
    @Preference static protected String es_url;
    @Preference static protected String es_index;

    static
    {
        AnnotatedPreferences.initialize(EsLogPreferences.class,
                "/eslog_preferences.properties");
    }
}
