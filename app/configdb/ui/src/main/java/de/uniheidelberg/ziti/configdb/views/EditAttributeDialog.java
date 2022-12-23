package de.uniheidelberg.ziti.configdb.views;

import de.uniheidelberg.ziti.configdb.models.Attribute;
import de.uniheidelberg.ziti.configdb.models.ConfigurationTree;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

public class EditAttributeDialog extends Dialog<Attribute>
{
    private TextField textName;
    private TextField textValue;

    public EditAttributeDialog()
    {
        super();
        create();
        getDialogPane().lookupButton(ButtonType.OK).setDisable(true);
    }

    public EditAttributeDialog(final String oldName, final String oldValue)
    {
        super();
        create();
        this.textName.setText(oldName);
        this.textValue.setText(oldValue);
    }

    public void create()
    {
        setTitle("Edit Attribute");
        setHeaderText("Message");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);

        final var layout = new GridPane();

        // first row
        layout.add(new Label("Name"), 0, 0);
        this.textName = new TextField();
        layout.add(this.textName, 1, 0);
        this.textName.setOnKeyTyped(e -> {
            // verify the full node name
            getDialogPane().lookupButton(ButtonType.OK).setDisable(
                    !ConfigurationTree.isValidXMLName(this.textName.getText()));
        });

        // second row
        layout.add(new Label("Value"), 0, 1);
        this.textValue = new TextField();
        layout.add(this.textValue, 1, 1);

        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    protected Attribute buttonPressed(ButtonType type)
    {
        if (type != ButtonType.OK)
        {
            return null;
        }
        return new Attribute(this.textName.getText(), this.textValue.getText());
    }
}
