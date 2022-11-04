package de.uniheidelberg.ziti.configdb;

import org.phoebus.framework.workbench.ApplicationService;
import org.phoebus.ui.javafx.ImageCache;
import org.phoebus.ui.spi.MenuEntry;

import javafx.scene.image.Image;

@SuppressWarnings("nls")
public class ConfigDBMenuEntry implements MenuEntry
{
    @Override
    public String getName()
    {
        return ConfigDBApp.DISPLAY_NAME;
    }

    @Override
    public Image getIcon()
    {
        return ImageCache.getImage(ConfigDBApp.class, "/icons/config.png");
    }

    @Override
    public String getMenuPath()
    {
        return "Utility";
    }

    @Override
    public Void call() throws Exception
    {
        ApplicationService.createInstance(ConfigDBApp.NAME);
		return null;
    }
}
