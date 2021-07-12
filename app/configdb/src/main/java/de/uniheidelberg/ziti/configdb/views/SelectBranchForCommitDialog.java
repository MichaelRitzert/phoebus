package de.uniheidelberg.ziti.configdb.views;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.DBBranchInfo;
import javafx.scene.control.Dialog;
import javafx.util.Pair;

public class SelectBranchForCommitDialog extends Dialog<Pair<String, Boolean>>
{
    Button btnCurrent;
    private Button btnNew;
    private final DBBranchInfo branch;
    private Label lblCurrent;
    private String newBranchName;
    private boolean newBranchRequested;
    Text textNew;

    public SelectBranchForCommitDialog(final DBBranchInfo branch)
    {
        super();
        this.branch = branch;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.SelectBranchForCommitDialog_Title);
        setMessage(Messages.SelectBranchForCommitDialog_Message);
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        final Composite area = (Composite) super.createDialogArea(parent);
        final Composite container = new Composite(area, SWT.NONE);
        container.setLayoutData(new GridData(
                GridData.FILL_VERTICAL | GridData.FILL_HORIZONTAL));
        final GridLayout layout = new GridLayout();
        layout.numColumns = 2;
        container.setLayout(layout);

        this.btnCurrent = new Button(container, SWT.RADIO);
        this.btnCurrent
                .setText(Messages.SelectBranchForCommitDialog_CurrentButton);
        this.lblCurrent = new Label(container, SWT.LEFT);
        this.btnNew = new Button(container, SWT.RADIO);
        this.btnNew.setText(Messages.SelectBranchForCommitDialog_NewButton);
        this.textNew = new Text(container, SWT.SINGLE);
        this.textNew.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        if (null != this.branch)
        {
            this.btnCurrent.setSelection(true);
            this.lblCurrent.setText(this.branch.getBranchName());
            this.textNew.setEnabled(false);
        }
        else
        {
            this.btnCurrent.setEnabled(false);
            this.lblCurrent.setEnabled(false);
            this.btnNew.setSelection(true);
            this.textNew.setText("trunk");//$NON-NLS-1$
            this.textNew.setSelection(0, this.textNew.getText().length());
            this.textNew.setFocus();
        }

        this.btnCurrent.addSelectionListener(new SelectionListener()
        {

            @Override
            public void widgetDefaultSelected(SelectionEvent e)
            {
                // empty
            }

            @SuppressWarnings("synthetic-access")
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                // called whenever the state changes, i.e. also when btnNew is
                // selected.
                if (SelectBranchForCommitDialog.this.btnCurrent.getSelection())
                {
                    SelectBranchForCommitDialog.this.textNew.setEnabled(false);
                    getButton(IDialogConstants.OK_ID).setEnabled(true);
                }
                else
                {
                    SelectBranchForCommitDialog.this.textNew.setEnabled(true);
                    getButton(IDialogConstants.OK_ID).setEnabled(
                            !SelectBranchForCommitDialog.this.textNew.getText()
                                    .isEmpty());
                }
            }
        });

        this.textNew.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID)
                    .setEnabled(!this.textNew.getText().isEmpty());
        });

        return area;
    }

    public String getNewBranchName()
    {
        return this.newBranchName;
    }

    public boolean isNewBranchRequested()
    {
        return this.newBranchRequested;
    }

    @Override
    protected void okPressed()
    {
        this.newBranchRequested = this.btnNew.getSelection();
        this.newBranchName = this.textNew.getText();
        super.okPressed();
    }
}
