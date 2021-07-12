package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import javafx.scene.control.Dialog;

public class SelectFileForCommitDialog extends Dialog<String>
{
    Button btnCurrent;
    private Button btnNew;
    private String description;
    private final DBFileInfo file;
    private Label lblCurrent;
    private String newFileName;
    private boolean newFileRequested;

    Text textComment;
    Text textNew;

    public SelectFileForCommitDialog(final DBFileInfo file)
    {
        super();
        this.file = file;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.SelectFileForCommitDialog_Title);
        setMessage(Messages.SelectFileForCommitDialog_Message);
        if (null == this.file)
        {
            getButton(IDialogConstants.OK_ID).setEnabled(false);
        }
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
                .setText(Messages.SelectFileForCommitDialog_CurrentButton);
        this.lblCurrent = new Label(container, SWT.LEFT);
        this.btnNew = new Button(container, SWT.RADIO);
        this.btnNew.setText(Messages.SelectFileForCommitDialog_NewButton);
        this.textNew = new Text(container, SWT.SINGLE);
        this.textNew.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        new Label(container, SWT.LEFT)
                .setText(Messages.SelectFileForCommitDialog_DescriptionLabel);
        this.textComment = new Text(container, SWT.SINGLE);
        this.textComment.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        if (null != this.file)
        {
            this.btnCurrent.setSelection(true);
            this.lblCurrent.setText(this.file.getFileName());
            this.textNew.setEnabled(false);
            this.textComment.setEnabled(false);
        }
        else
        {
            this.btnCurrent.setEnabled(false);
            this.lblCurrent.setEnabled(false);
            this.btnNew.setSelection(true);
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
                if (SelectFileForCommitDialog.this.btnCurrent.getSelection())
                {
                    SelectFileForCommitDialog.this.textNew.setEnabled(false);
                    SelectFileForCommitDialog.this.textComment
                            .setEnabled(false);
                    getButton(IDialogConstants.OK_ID).setEnabled(true);
                }
                else
                {
                    SelectFileForCommitDialog.this.textNew.setEnabled(true);
                    SelectFileForCommitDialog.this.textComment.setEnabled(true);
                    getButton(IDialogConstants.OK_ID)
                            .setEnabled(!SelectFileForCommitDialog.this.textNew
                                    .getText().isEmpty());
                }
            }
        });

        this.textNew.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID)
                    .setEnabled(!this.textNew.getText().isEmpty());
        });

        return area;
    }

    public String getDescription()
    {
        return this.description;
    }

    public String getNewFileName()
    {
        return this.newFileName;
    }

    public boolean isNewFileRequested()
    {
        return this.newFileRequested;
    }

    @Override
    protected void okPressed()
    {
        this.newFileRequested = this.btnNew.getSelection();
        this.newFileName = this.textNew.getText();
        this.description = this.textComment.getText();
        super.okPressed();
    }
}
