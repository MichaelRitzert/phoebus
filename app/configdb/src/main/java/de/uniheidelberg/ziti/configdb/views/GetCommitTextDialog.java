package de.uniheidelberg.ziti.configdb.views;

import de.uniheidelberg.ziti.configdb.Messages;
import javafx.scene.control.Dialog;

public class GetCommitTextDialog extends Dialog<String>
{
    private String comment;
    Text textNew;

    public GetCommitTextDialog()
    {
        super();
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.GetCommitTextDialog_Title);
        setMessage(Messages.GetCommitTextDialog_Message);
        getButton(IDialogConstants.OK_ID).setEnabled(false);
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

        new Label(container, SWT.LEFT)
                .setText(Messages.GetCommitTextDialog_CommentLabel);
        this.textNew = new Text(container, SWT.SINGLE);
        this.textNew.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
        this.textNew.addModifyListener((ModifyEvent e) -> {
            getButton(IDialogConstants.OK_ID)
                    .setEnabled(!this.textNew.getText().isEmpty());
        });

        return area;
    }

    public String getComment()
    {
        return this.comment;
    }

    @Override
    protected void okPressed()
    {
        this.comment = this.textNew.getText();
        super.okPressed();
    }
}
