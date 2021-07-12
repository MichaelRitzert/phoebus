package de.uniheidelberg.ziti.configdb;

import java.net.URL;

import org.phoebus.framework.spi.AppDescriptor;
import org.phoebus.framework.spi.AppInstance;

import de.uniheidelberg.ziti.configdb.views.ConfigDBView;

@SuppressWarnings("nls")
public class ConfigDBApp implements AppDescriptor {
    static final String NAME = "ConfigDB";
    static final String DISPLAY_NAME = "Configuration Database";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }

    @Override
    public URL getIconURL() {
        return ConfigDBApp.class.getResource("/icons/config.png");
    }

    @Override
    public void start() {
        // EsLog.prepare();
    }

    @Override
    public AppInstance create() {
        if (ConfigDBView.INSTANCE == null) {
            try {
                ConfigDBView.INSTANCE = new ConfigDBView(this);
            } catch (Exception ex) {
                return null;
            }
        } /*else
            ConfigDBView.INSTANCE.raise(); TODO */
        return ConfigDBView.INSTANCE;
    }
}
