package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.VerifyEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;

public class EditAttributeDialog extends TitleAreaDialog
{
    Text textName;
    private Text textValue;
    private String attributeName; // < valid on OK click
    private String attributeValue; // < valid on OK click

    public EditAttributeDialog(Shell parentShell)
    {
        this(parentShell, "", ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    public EditAttributeDialog(Shell parentShell, final String oldName,
            final String oldValue)
    {
        super(parentShell);
        this.attributeName = oldName;
        this.attributeValue = oldValue;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle("Edit Attribute");
        setMessage("Message");
        getButton(IDialogConstants.OK_ID).setEnabled(false);
        this.textName.setText(this.attributeName);
        this.textValue.setText(this.attributeValue);
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        // getButton(IDialogConstants.OK_ID).setEnabled(false);
        final Composite area = (Composite) super.createDialogArea(parent);
        final Composite container = new Composite(area, SWT.NONE);
        container.setLayoutData(new GridData(
                GridData.FILL_VERTICAL | GridData.FILL_HORIZONTAL));
        final GridLayout layout = new GridLayout();
        layout.numColumns = 2;
        container.setLayout(layout);

        // first row
        new Label(container, SWT.LEFT).setText("Name");
        this.textName = new Text(container, SWT.SINGLE);
        this.textName.setLayoutData(
                new GridData(GridData.FILL, GridData.CENTER, true, false));
        this.textName.addModifyListener((ModifyEvent e) -> {
            // verify the full node name
            getButton(IDialogConstants.OK_ID).setEnabled(
                    ConfigurationTree.isValidXMLName(this.textName.getText()));
        });

        this.textName.addVerifyListener((VerifyEvent e) -> {
            // verify each character
            // 0 happens in RAP and when setting text via .setText().
            e.doit = e.character == 0;
            e.doit |= e.character == SWT.BS;
            e.doit |= e.character == SWT.DEL;
            e.doit |= ConfigurationTree.isValidXMLChar(e.character);
        });

        // second row
        new Label(container, SWT.LEFT).setText("Value");
        this.textValue = new Text(container, SWT.SINGLE);
        this.textValue.setLayoutData(
                new GridData(GridData.FILL, GridData.CENTER, true, false));

        return area;
    }

    public String getAttributeName()
    {
        return this.attributeName;
    }

    public String getAttributeValue()
    {
        return this.attributeValue;
    }

    @Override
    protected void okPressed()
    {
        this.attributeName = this.textName.getText();
        this.attributeValue = this.textValue.getText();
        super.okPressed();
    }
}
