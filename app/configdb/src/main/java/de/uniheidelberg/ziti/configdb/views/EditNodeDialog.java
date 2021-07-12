package de.uniheidelberg.ziti.configdb.views;

import java.util.HashMap;
import java.util.Map;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import javafx.scene.control.Dialog;

/**
 * Dialog to edit a non-leaf node.
 * 
 * The node is only altered when OK is clicked.
 * 
 * @author Michael Ritzert <michael.ritzert@ziti.uni-heidelberg.de>
 */
public class EditNodeDialog extends Dialog<NodeData>
{
    private final NodeData node;
    Text textName;
    private final boolean isNew;
    private Map<String, String> attributes;

    public EditNodeDialog(final NodeData node, boolean isNew)
    {
        super();
        this.node = node;
        this.isNew = isNew;
        if (null == this.node)
        {
            throw new IllegalArgumentException();
        }
        if (!this.isNew)
        {
            this.attributes = this.node.getAttributes();
        }
        else
        {
            this.attributes = new HashMap<>();
        }
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.EditNodeDialog_Title);
        setMessage(Messages.EditNodeDialog_Message);
        getButton(IDialogConstants.OK_ID)
                .setEnabled(!this.textName.getText().isEmpty());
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
        new Label(container, SWT.LEFT).setText(Messages.EditNodeDialog_Name);
        this.textName = new Text(container, SWT.SINGLE);
        this.textName.setText(this.node.getName());
        this.textName.setLayoutData(
                new GridData(GridData.FILL, GridData.CENTER, true, false));
        this.textName.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID).setEnabled(
                    ConfigurationTree.isValidXMLName(this.textName.getText()));
        });

        this.textName.addVerifyListener(new VerifyListener()
        {

            // verify each character
            @Override
            public void verifyText(VerifyEvent e)
            {
                if (SingleSourcePlugin.isRAP())
                {
                    // // for some reason, all chars come in as 0 when using
                    // RAP.
                    e.doit = true;
                }
                else
                {
                    e.doit = e.character == SWT.BS;
                    e.doit |= e.character == SWT.DEL;
                    e.doit |= ConfigurationTree.isValidXMLChar(e.character);
                }
            }
        });

        // second row
        new AttributeEditor(container, this.attributes).setLayoutData(
                new GridData(GridData.FILL, GridData.FILL, true, true, 2, 1));
        return area;
    }

    @Override
    protected void okPressed()
    {
        this.node.setName(this.textName.getText());
        this.node.setAttributes(this.attributes);
        super.okPressed();
    }
}
