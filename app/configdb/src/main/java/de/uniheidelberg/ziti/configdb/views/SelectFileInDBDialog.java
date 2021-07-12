package de.uniheidelberg.ziti.configdb.views;

import java.util.List;

import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.stage.Window;
import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;

public class SelectFileInDBDialog extends Dialog<DBFileInfo>
{

    private Label searchText;
    private TableView resultTable;
    private DBFileInfo selectedFile;

    public SelectFileInDBDialog()
    {
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.SelectFileInDBDialog_Title);
        setMessage(Messages.SelectFileInDBDialog_Message);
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
        layout.numColumns = 3;
        container.setLayout(layout);

        final Label lbl = new Label(container, SWT.LEFT);
        lbl.setText(Messages.SelectFileInDBDialog_SearchLabel);

        this.searchText = new Text(container, SWT.SINGLE);
        this.searchText.setText("%"); //$NON-NLS-1$
        this.searchText.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        final Button searchButton = new Button(container, SWT.PUSH);
        searchButton.setText(Messages.SelectFileInDBDialog_SearchButton);
        searchButton.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                search();
            }
        });

        final Table table = new Table(container,
                SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL);
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setEnabled(false);
        final GridData gridData = new GridData();
        gridData.horizontalAlignment = GridData.FILL;
        gridData.horizontalSpan = 3;
        gridData.verticalAlignment = GridData.FILL;
        gridData.grabExcessVerticalSpace = true;
        gridData.heightHint = 100;
        table.setLayoutData(gridData);

        this.resultTable = new TableViewer(table);
        final TableViewerColumn col1 = new TableViewerColumn(this.resultTable,
                SWT.LEFT);
        ColumnViewerToolTipSupport.enableFor(this.resultTable);
        col1.getColumn().setText(Messages.SelectFileInDBDialog_ColumnName);
        col1.getColumn().setWidth(400);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((DBFileInfo) element).getFileName();
            }

            @Override
            public String getToolTipText(Object element)
            {
                return ((DBFileInfo) element).getDescription();
            }
        });

        this.resultTable.setContentProvider(new IStructuredContentProvider()
        {

            @Override
            public void dispose()
            {
                // nothing to do, here
            }

            @SuppressWarnings("unchecked")
            @Override
            public Object[] getElements(Object inputElement)
            {
                return ((List<DBFileInfo>) inputElement).toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here
            }
        });

        this.resultTable.setInput(null);

        area.pack();
        container.pack();
        return area;
    }

    public DBFileInfo getSelectedFile()
    {
        return this.selectedFile;
    }

    @Override
    protected void okPressed()
    {
        final IStructuredSelection sel = (IStructuredSelection) this.resultTable
                .getSelection();
        final DBFileInfo entry = (DBFileInfo) sel.getFirstElement();
        this.selectedFile = entry;
        super.okPressed();
    }

    void search()
    {
        try (DBReader reader = new DBReader())
        {
            String pattern = this.searchText.getText();
            if (pattern.isEmpty())
            {
                pattern = "%"; //$NON-NLS-1$
            }
            final List<DBFileInfo> result = reader.getFileListing(pattern);
            getButton(IDialogConstants.OK_ID).setEnabled(!result.isEmpty());
            this.resultTable.getTable().setEnabled(!result.isEmpty());
            if (result.isEmpty())
            {
                this.resultTable.setInput(null);
                setErrorMessage(Messages.SelectFileInDBDialog_NoResultsError);
                return;
            }
            this.resultTable.setInput(result);
            this.resultTable.setSelection(
                    new StructuredSelection(this.resultTable.getElementAt(0)),
                    true);
            setErrorMessage(null);
        }
        catch (final Exception e)
        {
            setErrorMessage(e.getMessage());
        }
    }
}
