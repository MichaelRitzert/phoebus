package de.uniheidelberg.ziti.configdb.views;

import java.util.HashMap;
import java.util.Map;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import de.uniheidelberg.ziti.configdb.models.NodeData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/**
 * Dialog to edit a non-leaf node.
 * 
 * @author Michael Ritzert <michael.ritzert@ziti.uni-heidelberg.de>
 */
public class EditNodeDialog extends Dialog<NodeData>
{
    private final NodeData node;
    private TextField textName;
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

        setTitle(Messages.EditNodeDialog_Title);
        setHeaderText(Messages.EditNodeDialog_Message);

        final var layout = new GridPane();

        // first row
        layout.add(new Label(Messages.EditNodeDialog_Name), 0, 0);
        this.textName = new TextField();
        this.textName.setText(this.node.getName());
        layout.add(this.textName, 1, 0);
        this.textName.setOnKeyPressed(e -> {
            getDialogPane().lookupButton(ButtonType.OK).setDisable(
                    !ConfigurationTree.isValidXMLName(this.textName.getText()));
        });

        // second row
        layout.add(new AttributeEditor(this.attributes), 0, 1, 2, 1);

        getDialogPane().setContent(layout);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.OK)
                .setDisable(this.textName.getText().isEmpty());

        setResultConverter(this::buttonPressed);
    }

    protected NodeData buttonPressed(ButtonType button)
    {
        if (button != ButtonType.OK)
        {
            return null;
        }
        final var nd = new NodeData();
        nd.setName(this.textName.getText());
        nd.setAttributes(this.attributes);
        return nd;
    }
}
