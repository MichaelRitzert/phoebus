package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.StringFieldEditor;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

import de.uniheidelberg.ziti.configdb.Activator;
import de.uniheidelberg.ziti.configdb.Messages;

public class PreferencesDB extends FieldEditorPreferencePage
        implements IWorkbenchPreferencePage
{
    public PreferencesDB()
    {
        final IPreferenceStore store = new ScopedPreferenceStore(
                InstanceScope.INSTANCE, Activator.PLUGIN_ID);
        setPreferenceStore(store);
        setMessage(Messages.Preferences_Message);
    }

    @Override
    protected void createFieldEditors()
    {
        final Composite parent = getFieldEditorParent();

        addField(new StringFieldEditor(PreferenceConstants.RDB_URL,
                Messages.Preferences_RDB_URL, parent));
        addField(new StringFieldEditor(PreferenceConstants.RDB_USER,
                Messages.Preferences_RDB_User, parent));

        final StringFieldEditor password = new StringFieldEditor(
                PreferenceConstants.RDB_PASSWORD,
                Messages.Preferences_RDB_Password, parent)
        {
            @Override
            protected void doFillIntoGrid(Composite parent, int numColumns)
            {
                super.doFillIntoGrid(parent, numColumns);
                getTextControl().setEchoChar('*');
            }
        };

        addField(password);
    }

    @Override
    public void init(IWorkbench workbench)
    {
        // NOP
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt)
    {
        super.propertyChange(evt);
        setMessage(Messages.Preferences_RestartMessage);
    }

}
