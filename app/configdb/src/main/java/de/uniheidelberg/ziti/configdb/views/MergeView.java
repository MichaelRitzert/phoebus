package de.uniheidelberg.ziti.configdb.views;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import javafx.scene.control.Dialog;

/**
 * Dialog that displays the leaf nodes of a configuration set with the option to
 * select them for merging.
 * 
 * @author Michael Ritzert
 * @since 0.1.1
 */
public class MergeView extends Dialog<Set<NodeData>>
{
    private NodeData rootNode;
    private CheckboxTreeViewer treeViewer;
    /**
     * The selected nodes.
     * 
     * Filled in in okPressed().
     */
    private Set<NodeData> result = null;

    protected MergeView(final NodeData rootNode)
    {
        super();
        setShellStyle(getShellStyle() | SWT.RESIZE);
        this.rootNode = rootNode;
    }

    @Override
    public void create()
    {
        super.create();
        setTitle(Messages.MergeView_Title);
        setMessage(Messages.MergeView_Message);
    }

    @Override
    protected Control createDialogArea(Composite parent)
    {
        Composite container = (Composite) super.createDialogArea(parent);

        this.treeViewer = new ContainerCheckedTreeViewer(container);
        container.setLayout(new GridLayout());
        final GridData gd = new GridData(SWT.FILL, SWT.FILL, true, true, 1, 1);
        gd.widthHint = 500;
        gd.heightHint = 300;
        this.treeViewer.getTree().setLayoutData(gd);
        this.treeViewer.setContentProvider(new ConfigTreeContentProvider());
        this.treeViewer.setLabelProvider(new DelegatingStyledCellLabelProvider(
                new ConfigTreeLabelProvider()));
        this.treeViewer.setInput(new ConfigurationTree(this.rootNode));
        return container;
    }

    public Set<NodeData> getSelectedNodes()
    {
        return this.result;
    }

    @Override
    protected void okPressed()
    {
        this.result = Arrays.stream(this.treeViewer.getCheckedElements())
                .map(o -> (NodeData) o).collect(Collectors.toSet());
        super.okPressed();
    }
}
