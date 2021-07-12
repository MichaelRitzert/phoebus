package de.uniheidelberg.ziti.configdb.views;

import org.eclipse.jface.viewers.ListViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Dialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.List;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

public class LoadFromDatabaseDialog extends Dialog
{

    protected Object result;
    protected Shell shell;
    Text nameEdit;
    private List dateList;
    private Button btnSearch;
    private List nameList;
    private Button btnLatest;

    /**
     * Create the dialog.
     *
     * @param parent
     * @param style
     */
    public LoadFromDatabaseDialog(Shell parent, int style)
    {
        super(parent, style);
        setText("Load from Database");
    }

    /**
     * Create contents of the dialog.
     */
    private void createContents()
    {
        this.shell = new Shell(getParent(),
                SWT.DIALOG_TRIM | SWT.RESIZE | SWT.APPLICATION_MODAL);
        this.shell.setLayout(new GridLayout(2, true));

        final Composite composite_1 = new Composite(this.shell, SWT.NONE);
        composite_1.setLayout(new GridLayout(2, false));
        composite_1.setLayoutData(
                new GridData(SWT.FILL, SWT.FILL, false, false, 2, 1));

        final Label lblBranch = new Label(composite_1, SWT.NONE);
        lblBranch.setText("Branch");

        this.nameEdit = new Text(composite_1, SWT.BORDER);
        this.nameEdit.addModifyListener((ModifyEvent e) -> {
            getBtnSearch().setEnabled(!this.nameEdit.getText().isEmpty());
        });
        this.nameEdit.setLayoutData(
                new GridData(SWT.FILL, SWT.CENTER, true, false, 1, 1));

        this.btnSearch = new Button(this.shell, SWT.NONE);
        this.btnSearch.setEnabled(false);
        this.btnSearch.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
            }
        });
        this.btnSearch.setLayoutData(
                new GridData(SWT.FILL, SWT.FILL, true, false, 2, 1));
        this.btnSearch.setText("Search");

        final ListViewer nameListViewer = new ListViewer(this.shell,
                SWT.BORDER | SWT.V_SCROLL);
        this.nameList = nameListViewer.getList();
        this.nameList.setEnabled(false);
        final GridData gd_nameList = new GridData(SWT.FILL, SWT.FILL, true,
                false, 1, 3);
        gd_nameList.minimumHeight = 50;
        gd_nameList.minimumWidth = 50;
        this.nameList.setLayoutData(gd_nameList);

        final Label lblCommitIddate = new Label(this.shell, SWT.NONE);
        lblCommitIddate.setLayoutData(
                new GridData(SWT.LEFT, SWT.CENTER, true, false, 1, 1));
        lblCommitIddate.setText("Commit id (Date)");

        this.btnLatest = new Button(this.shell, SWT.CHECK);
        this.btnLatest.setEnabled(false);
        this.btnLatest.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
            }
        });
        this.btnLatest.setLayoutData(
                new GridData(SWT.LEFT, SWT.CENTER, true, false, 1, 1));
        this.btnLatest.setText("Latest");

        final ListViewer dateListViewer = new ListViewer(this.shell,
                SWT.BORDER | SWT.V_SCROLL);
        this.dateList = dateListViewer.getList();
        this.dateList.setEnabled(false);
        final GridData gd_dateList = new GridData(SWT.FILL, SWT.FILL, true,
                true, 1, 1);
        gd_dateList.minimumWidth = 50;
        gd_dateList.minimumHeight = 50;
        gd_dateList.heightHint = 50;
        this.dateList.setLayoutData(gd_dateList);
        @SuppressWarnings("unused")
        final Label label = new Label(this.shell, SWT.NONE);

        final Composite composite = new Composite(this.shell, SWT.NONE);
        composite.setLayoutData(
                new GridData(SWT.RIGHT, SWT.CENTER, true, false, 1, 1));
        composite.setLayout(new GridLayout(2, true));

        final Button btnOk = new Button(composite, SWT.NONE);
        btnOk.setEnabled(false);
        btnOk.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
            }
        });
        btnOk.setLayoutData(
                new GridData(SWT.FILL, SWT.FILL, false, false, 1, 1));
        btnOk.setText("OK");

        final Button btnCancel = new Button(composite, SWT.NONE);
        btnCancel.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
            }
        });
        btnCancel.setLayoutData(
                new GridData(SWT.FILL, SWT.FILL, false, false, 1, 1));
        btnCancel.setText("Cancel");
    }

    protected Button getBtnLatest()
    {
        return this.btnLatest;
    }

    protected Button getBtnSearch()
    {
        return this.btnSearch;
    }

    protected List getDateList()
    {
        return this.dateList;
    }

    protected Text getNameEdit()
    {
        return this.nameEdit;
    }

    protected List getNameList()
    {
        return this.nameList;
    }

    /**
     * Open the dialog.
     *
     * @return the result
     */
    public Object open()
    {
        createContents();
        this.shell.open();
        this.shell.layout();
        final Display display = getParent().getDisplay();
        while (!this.shell.isDisposed())
        {
            if (!display.readAndDispatch())
            {
                display.sleep();
            }
        }
        return this.result;
    }
}
