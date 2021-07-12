package de.uniheidelberg.ziti.configdb.views;

import java.util.HashMap;
import java.util.Map;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.CDataLeafData;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.DoubleLeafData;
import de.uniheidelberg.ziti.configdb.models.IntegerLeafData;
import de.uniheidelberg.ziti.configdb.models.LeafData;
import de.uniheidelberg.ziti.configdb.models.StringLeafData;
import javafx.scene.control.Dialog;

/**
 * Dialog to edit a leaf node.
 * 
 * Since the type of the node can change, a new node is created when OK is
 * clicked. It can be accessed via getNewNode().
 * 
 * @author Michael Ritzert <michael.ritzert@ziti.uni-heidelberg.de> *
 */
public class EditLeafDialog extends Dialog<LeafData>
{
    /** The input node. */
    private final LeafData oldNode;
    /**
     * The modified node.
     * 
     * Valid after okPressed().
     */
    private LeafData newNode = null;
    private Text textName;
    private Text textValue;
    private final boolean isNew;
    Button btnCdata;
    Button btnDouble;
    Button btnInt;
    Button btnString;
    private Map<String, String> attributes;

    public EditLeafDialog(final LeafData node, boolean isNew)
    {
        this.oldNode = node;
        this.isNew = isNew;
        if (!this.isNew)
        {
            if (null == this.oldNode)
            {
                throw new IllegalArgumentException();
            }
            this.attributes = this.oldNode.getAttributes();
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
        setTitle(Messages.EditLeafDialog_Title);
        setMessage(Messages.EditLeafDialog_Message);
        getButton(IDialogConstants.OK_ID)
                .setEnabled(!this.textName.getText().isEmpty());
        validate();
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
        layout.numColumns = 4;
        container.setLayout(layout);

        // first row
        new Label(container, SWT.LEFT).setText(Messages.EditLeafDialog_Name);
        this.textName = new Text(container, SWT.SINGLE);
        if (!this.isNew)
        {
            this.textName.setText(this.oldNode.getName());
        }
        this.textName.setLayoutData(new GridData(GridData.FILL, GridData.CENTER,
                true, false, 3 /* hor. span */, 1));
        this.textName.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID).setEnabled(validate());
        });

        this.textName.addVerifyListener((VerifyEvent e) -> {
            // verify each character
            e.doit = e.character == SWT.BS;
            e.doit |= e.character == SWT.DEL;
            e.doit |= ConfigurationTree.isValidXMLChar(e.character);
            e.doit |= e.character == 0; // RAP / copy+paste
        });

        // second row
        this.btnDouble = new Button(container, SWT.RADIO);
        this.btnDouble.setText(Messages.EditLeafDialog_Float);
        this.btnDouble.addSelectionListener(new SelectionAdapter()
        {
            @SuppressWarnings("synthetic-access")
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                getButton(IDialogConstants.OK_ID).setEnabled(validate());
            }
        });
        this.btnInt = new Button(container, SWT.RADIO);
        this.btnInt.setText(Messages.EditLeafDialog_Integer);
        this.btnInt.addSelectionListener(new SelectionAdapter()
        {
            @SuppressWarnings("synthetic-access")
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                getButton(IDialogConstants.OK_ID).setEnabled(validate());
            }
        });
        this.btnString = new Button(container, SWT.RADIO);
        this.btnString.setText(Messages.EditLeafDialog_String);

        this.btnCdata = new Button(container, SWT.RADIO);
        this.btnCdata.setText(Messages.EditLeafDialog_CData);

        if (this.isNew)
        {
            this.btnDouble.setSelection(true);
        }
        else
        {
            if (this.oldNode instanceof DoubleLeafData)
            {
                this.btnDouble.setSelection(true);
                this.btnCdata.setEnabled(false);
            }
            else if (this.oldNode instanceof IntegerLeafData)
            {
                this.btnInt.setSelection(true);
                this.btnCdata.setEnabled(false);
            }
            else if (this.oldNode instanceof StringLeafData)
            {
                this.btnString.setSelection(true);
                this.btnCdata.setEnabled(false);
            }
            else if (this.oldNode instanceof CDataLeafData)
            {
                this.btnCdata.setSelection(true);
                // no CDATA editing in this dialog.
                this.btnDouble.setEnabled(false);
                this.btnInt.setEnabled(false);
                this.btnString.setEnabled(false);
                this.btnCdata.setEnabled(false);
            }
        }

        // third row
        new Label(container, SWT.LEFT).setText(Messages.EditLeafDialog_Value);
        this.textValue = new Text(container, SWT.SINGLE);
        if (!this.isNew)
        {
            this.textValue.setText(this.oldNode.toString());
        }
        this.textValue.setLayoutData(new GridData(GridData.FILL,
                GridData.CENTER, true, false, 3 /* hor. span */, 1));
        this.textValue.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID).setEnabled(validate());
        });

        this.textValue.addVerifyListener((VerifyEvent e) -> {
            // verify each character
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
                if (this.btnDouble.getSelection())
                {
                    e.doit |= "0123456789,.e-".indexOf(String //$NON-NLS-1$
                            .valueOf(e.character)) != -1;
                }
                else if (this.btnInt.getSelection())
                {
                    e.doit |= "0123456789-".indexOf(String //$NON-NLS-1$
                            .valueOf(e.character)) != -1;
                }
                else
                {
                    e.doit |= true; // String accepts everything
                }
            }
        });

        // forth row
        new AttributeEditor(container, this.attributes).setLayoutData(
                new GridData(GridData.FILL, GridData.FILL, true, true, 4, 1));
        return area;
    }

    public LeafData getNewNode()
    {
        return this.newNode;
    }

    @Override
    protected void okPressed()
    {
        final String nodeName = this.textName.getText();
        if (this.btnCdata.getSelection())
        {
            // TODO:
            // CDATA receives special treatment.
            if (!this.isNew && this.oldNode instanceof CDataLeafData)
            {
                this.newNode = new CDataLeafData(null, nodeName,
                        (CDataLeafData) this.oldNode);
            }
            else
            {
                this.newNode = new CDataLeafData(null, nodeName,
                        this.textValue.getText().getBytes());
            }

        }
        else
        {
            if (this.btnDouble.getSelection())
            {
                this.newNode = new DoubleLeafData(null, nodeName,
                        Double.parseDouble(this.textValue.getText()));
            }
            else if (this.btnInt.getSelection())
            {
                this.newNode = new IntegerLeafData(null, nodeName,
                        Long.parseLong(this.textValue.getText()));
            }
            else
            {
                this.newNode = new StringLeafData(null, nodeName,
                        this.textValue.getText());
            }
        }
        if (!this.isNew)
        {
            // make sure the history of the node stays connected
            this.oldNode.moveHistory(this.newNode);
        }
        this.attributes.forEach((k, v) -> this.newNode.addAttribute(k, v));
        super.okPressed();
    }

    protected boolean validate()
    {
        boolean valid = true;
        final Color bgBad = Display.getDefault().getSystemColor(SWT.COLOR_RED);
        // validate the node name
        if (!ConfigurationTree.isValidXMLName(this.textName.getText()))
        {
            this.textName.setBackground(bgBad);
            valid = false;
        }
        else
        {
            this.textName.setBackground(null);
        }

        // and the value
        if (this.btnDouble.getSelection())
        {
            try
            {
                Double.parseDouble(this.textValue.getText());
                this.textValue.setBackground(null);
            }
            catch (final NumberFormatException ed)
            {
                this.textValue.setBackground(bgBad);
                valid = false;
            }
        }
        else if (this.btnInt.getSelection())
        {
            try
            {
                Long.parseLong(this.textValue.getText());
                this.textValue.setBackground(null);
            }
            catch (final NumberFormatException ei)
            {
                this.textValue.setBackground(bgBad);
                valid = false;
            }
        }
        else
        {
            // we don't handle empty strings well, yet…
            if (this.textValue.getText().isEmpty())
            {
                this.textValue.setBackground(bgBad);
                valid = false;
            }
            else
            {
                this.textValue.setBackground(null);
            }
        }
        return valid;
    }
}
