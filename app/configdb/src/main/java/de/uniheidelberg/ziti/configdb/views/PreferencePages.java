package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import de.uniheidelberg.ziti.configdb.Messages;

public class PreferencePages extends PreferencePage
        implements IWorkbenchPreferencePage
{

    @Override
    protected Control createContents(final Composite parent)
    {
        final Label label = new Label(parent, SWT.NULL);
        label.setText(Messages.Preferences_Message);
        return label;
    }

    @Override
    public void init(final IWorkbench workbench)
    {
        // NOP
    }
}
