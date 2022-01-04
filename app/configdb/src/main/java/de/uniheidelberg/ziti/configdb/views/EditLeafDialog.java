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
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;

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
    private TextField textName;
    private TextField textValue;
    private final boolean isNew;
    RadioButton btnCdata;
    RadioButton btnDouble;
    RadioButton btnInt;
    RadioButton btnString;
    private Map<String, String> attributes;

    public EditLeafDialog(final LeafData node, boolean isNew)
    {
        super();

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

        setTitle(Messages.EditLeafDialog_Title);
        setHeaderText(Messages.EditLeafDialog_Message);

        final var layout = new GridPane();

        // first row
        layout.add(new Label(Messages.EditLeafDialog_Name), 0, 0);
        this.textName = new TextField();
        if (!this.isNew)
        {
            this.textName.setText(this.oldNode.getName());
        }
        layout.add(this.textName, 1, 0, 3, 1);
        this.textName.setOnKeyTyped((KeyEvent e) -> {
            var c = e.getCharacter();
            System.out.println("Key typed: " + c);
            // verify each character
            var accept = ConfigurationTree.isValidXMLChar(c.charAt(0));
            if (!accept)
            {
                System.err.println("ignore!");
                // let the event disappear
                e.consume();
            }

            getDialogPane().lookupButton(ButtonType.OK).setDisable(!validate());
        });

        // second row
        final var group = new ToggleGroup();
        this.btnDouble = new RadioButton(Messages.EditLeafDialog_Float);
        this.btnDouble.setToggleGroup(group);
        this.btnDouble.setOnAction(event -> getDialogPane()
                .lookupButton(ButtonType.OK).setDisable(!validate()));
        layout.add(this.btnDouble, 0, 1);
        this.btnInt = new RadioButton(Messages.EditLeafDialog_Integer);
        this.btnInt.setToggleGroup(group);
        this.btnInt.setOnAction(event -> getDialogPane()
                .lookupButton(ButtonType.OK).setDisable(!validate()));
        layout.add(this.btnInt, 1, 1);
        this.btnString = new RadioButton(Messages.EditLeafDialog_String);
        this.btnString.setToggleGroup(group);
        layout.add(this.btnString, 2, 1);
        this.btnCdata = new RadioButton(Messages.EditLeafDialog_CData);
        this.btnCdata.setToggleGroup(group);
        layout.add(this.btnCdata, 3, 1);

        if (this.isNew)
        {
            this.btnDouble.setSelected(true);
        }
        else
        {
            if (this.oldNode instanceof DoubleLeafData)
            {
                this.btnDouble.setSelected(true);
                this.btnCdata.setDisable(true);
            }
            else if (this.oldNode instanceof IntegerLeafData)
            {
                this.btnInt.setSelected(true);
                this.btnCdata.setDisable(true);
            }
            else if (this.oldNode instanceof StringLeafData)
            {
                this.btnString.setSelected(true);
                this.btnCdata.setDisable(true);
            }
            else if (this.oldNode instanceof CDataLeafData)
            {
                this.btnCdata.setSelected(true);
                // no CDATA editing in this dialog.
                this.btnDouble.setDisable(true);
                this.btnInt.setDisable(true);
                this.btnString.setDisable(true);
                this.btnCdata.setDisable(true);
            }
        }

        // third row
        layout.add(new Label(Messages.EditLeafDialog_Value), 0, 2);
        this.textValue = new TextField();
        layout.add(this.textValue, 1, 2, 3, 1);
        if (!this.isNew)
        {
            this.textValue.setText(this.oldNode.toString());
        }
        /*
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
        */

        // forth row
        // layout.add(new AttributeEditor(this.attributes), 0, 3, 4, 1);

        validate();

        getDialogPane().getButtonTypes().addAll(ButtonType.OK);
        getDialogPane().lookupButton(ButtonType.OK)
                .setDisable(this.textName.getText().isEmpty());
        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    private LeafData buttonPressed(ButtonType button)
    {
        if (button != ButtonType.OK)
        {
            return null;
        }
        final String nodeName = this.textName.getText();
        LeafData newNode;
        if (this.btnCdata.isSelected())
        {
            // TODO:
            // CDATA receives special treatment.
            if (!this.isNew && this.oldNode instanceof CDataLeafData)
            {
                newNode = new CDataLeafData(null, nodeName,
                        (CDataLeafData) this.oldNode);
            }
            else
            {
                newNode = new CDataLeafData(null, nodeName,
                        this.textValue.getText().getBytes());
            }

        }
        else
        {
            if (this.btnDouble.isSelected())
            {
                newNode = new DoubleLeafData(null, nodeName,
                        Double.parseDouble(this.textValue.getText()));
            }
            else if (this.btnInt.isSelected())
            {
                newNode = new IntegerLeafData(null, nodeName,
                        Long.parseLong(this.textValue.getText()));
            }
            else
            {
                newNode = new StringLeafData(null, nodeName,
                        this.textValue.getText());
            }
        }
        if (!this.isNew)
        {
            // make sure the history of the node stays connected
            this.oldNode.moveHistory(newNode);
        }
        this.attributes.forEach((k, v) -> newNode.addAttribute(k, v));
        return newNode;
    }

    protected boolean validate()
    {
        boolean valid = true;
        final Background bgBad = new Background(
                new BackgroundFill(Color.RED, null, null));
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
        if (this.btnDouble.isSelected())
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
        else if (this.btnInt.isSelected())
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
