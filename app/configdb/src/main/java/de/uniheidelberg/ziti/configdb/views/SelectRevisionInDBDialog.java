package de.uniheidelberg.ziti.configdb.views;

import java.util.List;
import java.util.Map;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.io.DBReader;
import de.uniheidelberg.ziti.configdb.models.DBBranchHistory;
import de.uniheidelberg.ziti.configdb.models.DBCommitInfo;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import javafx.scene.control.Dialog;

public class SelectRevisionInDBDialog extends Dialog<DBCommitInfo>
{
    private Text searchText;
    private TableViewer resultTable;
    TableViewer revisionTable;
    Button btnLatest;
    private final DBFileInfo file;
    Map<String, DBBranchHistory> revisions;
    private DBCommitInfo selectedCommit;

    public SelectRevisionInDBDialog(final DBFileInfo file)
    {
        super();
        this.file = file;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.SelectRevisionInDBDialog_Title);
        setMessage(String.format(Messages.SelectRevisionInDBDialog_Message,
                this.file.getFileName()));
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
        layout.makeColumnsEqualWidth = true;
        container.setLayout(layout);

        final Composite topRow = new Composite(container, SWT.NONE);
        final GridData gridDataTop = new GridData();
        gridDataTop.horizontalAlignment = GridData.FILL;
        gridDataTop.grabExcessHorizontalSpace = true;
        gridDataTop.horizontalSpan = 2;
        topRow.setLayoutData(gridDataTop);
        final GridLayout layoutTop = new GridLayout();
        layoutTop.numColumns = 3;
        topRow.setLayout(layoutTop);

        final Label lbl = new Label(topRow, SWT.LEFT);
        lbl.setText(Messages.SelectRevisionInDBDialog_SearchLabel);

        this.searchText = new Text(topRow, SWT.SINGLE);
        this.searchText.setText("%"); //$NON-NLS-1$
        this.searchText.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        final Button searchButton = new Button(topRow, SWT.PUSH);
        searchButton.setText(Messages.SelectRevisionInDBDialog_SearchButton);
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
        gridData.verticalSpan = 2;
        gridData.verticalAlignment = GridData.FILL;
        gridData.grabExcessVerticalSpace = true;
        table.setLayoutData(gridData);

        this.resultTable = new TableViewer(table);
        final TableViewerColumn col1 = new TableViewerColumn(this.resultTable,
                SWT.LEFT);
        col1.getColumn()
                .setText(Messages.SelectRevisionInDBDialog_BranchColumn);
        col1.getColumn().setWidth(250);
        col1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return (String) element;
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
                return ((Map<String, DBBranchHistory>) inputElement).keySet()
                        .toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here
            }
        });

        this.resultTable
                .addSelectionChangedListener(new ISelectionChangedListener()
                {

                    @Override
                    public void selectionChanged(SelectionChangedEvent event)
                    {
                        final IStructuredSelection sel = (IStructuredSelection) event
                                .getSelection();
                        if (sel.isEmpty())
                        {
                            return;
                        }
                        final String entry = (String) sel.getFirstElement();
                        SelectRevisionInDBDialog.this.revisionTable.setInput(
                                SelectRevisionInDBDialog.this.revisions
                                        .get(entry).getCommits());
                        SelectRevisionInDBDialog.this.revisionTable
                                .setSelection(
                                        new StructuredSelection(
                                                SelectRevisionInDBDialog.this.revisionTable
                                                        .getElementAt(0)),
                                        true);
                    }
                });

        this.resultTable.setInput(null);

        this.btnLatest = new Button(container, SWT.CHECK);
        this.btnLatest.setText(Messages.SelectRevisionInDBDialog_LatestButton);
        this.btnLatest.setEnabled(false);
        this.btnLatest.addSelectionListener(new SelectionListener()
        {

            @Override
            public void widgetDefaultSelected(SelectionEvent e)
            {
                // nothing to do, here
            }

            @Override
            public void widgetSelected(SelectionEvent e)
            {
                final boolean latest = SelectRevisionInDBDialog.this.btnLatest
                        .getSelection();
                SelectRevisionInDBDialog.this.revisionTable.getTable()
                        .setEnabled(!latest);
            }
        });

        final Table tableR = new Table(container,
                SWT.SINGLE | SWT.FULL_SELECTION | SWT.V_SCROLL);
        tableR.setHeaderVisible(true);
        tableR.setLinesVisible(true);
        tableR.setEnabled(false);
        final GridData gridDataR = new GridData();
        gridDataR.horizontalAlignment = GridData.FILL;
        gridDataR.verticalAlignment = GridData.FILL;
        gridDataR.grabExcessVerticalSpace = true;
        gridDataR.heightHint = 100;
        tableR.setLayoutData(gridDataR);

        this.revisionTable = new TableViewer(tableR);
        ColumnViewerToolTipSupport.enableFor(this.revisionTable);
        final TableViewerColumn colR1 = new TableViewerColumn(
                this.revisionTable, SWT.LEFT);
        colR1.getColumn()
                .setText(Messages.SelectRevisionInDBDialog_CommitIdColumn);
        colR1.getColumn().setWidth(100);
        colR1.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return Long.toString(((DBCommitInfo) element).getId());
            }

            @Override
            public String getToolTipText(Object element)
            {
                return ((DBCommitInfo) element).getComment();
            }

        });
        final TableViewerColumn colR2 = new TableViewerColumn(
                this.revisionTable, SWT.LEFT);
        colR2.getColumn().setText(Messages.SelectRevisionInDBDialog_DateColumn);
        colR2.getColumn().setWidth(150);
        colR2.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return ((DBCommitInfo) element).getTimestamp().toString();
            }

            @Override
            public String getToolTipText(Object element)
            {
                return ((DBCommitInfo) element).getComment();
            }
        });

        this.revisionTable.setContentProvider(new IStructuredContentProvider()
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
                return ((List<DBCommitInfo>) inputElement).toArray();
            }

            @Override
            public void inputChanged(Viewer viewer, Object oldInput,
                    Object newInput)
            {
                // nothing to do, here
            }
        });

        area.pack();
        container.pack();
        return area;
    }

    public DBCommitInfo getSelectedCommit()
    {
        return this.selectedCommit;
    }

    @Override
    protected void okPressed()
    {
        if (this.btnLatest.getSelection())
        {
            @SuppressWarnings("unchecked")
            final List<DBCommitInfo> commits = (List<DBCommitInfo>) this.revisionTable
                    .getInput();
            this.selectedCommit = commits.get(0);
        }
        else
        {
            final IStructuredSelection sel = (IStructuredSelection) this.revisionTable
                    .getSelection();
            this.selectedCommit = (DBCommitInfo) sel.getFirstElement();
        }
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
            this.revisions = reader.getRevisions(this.file, pattern);
            final boolean ok = !this.revisions.isEmpty();
            this.btnLatest.setEnabled(ok);
            this.revisionTable.getTable().setEnabled(false);
            this.resultTable.getTable().setEnabled(ok);
            getButton(IDialogConstants.OK_ID).setEnabled(ok);
            if (ok)
            {
                this.resultTable.setInput(this.revisions);
                this.resultTable.setSelection(new StructuredSelection(
                        this.resultTable.getElementAt(0)), true);
                this.btnLatest.setSelection(true);
                setErrorMessage(null);
            }
            else
            {
                this.resultTable.setInput(null);
                this.revisionTable.setInput(null);
                setErrorMessage(
                        Messages.SelectRevisionInDBDialog_NoResultsError);
            }
        }
        catch (final Exception e)
        {
            setErrorMessage(e.getMessage());
        }
    }

}
