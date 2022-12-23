package de.uniheidelberg.ziti.configdb.views;

import java.util.Optional;

import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.DBBranchInfo;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

public class SelectBranchForCommitDialog extends Dialog<Optional<String>>
{
    private RadioButton btnCurrent;
    private RadioButton btnNew;
    private final DBBranchInfo branch;
    private Label lblCurrent;
    private TextField textNew;

    public SelectBranchForCommitDialog(final DBBranchInfo branch)
    {
        super();
        this.branch = branch;

        setTitle(Messages.SelectBranchForCommitDialog_Title);
        setHeaderText(Messages.SelectBranchForCommitDialog_Message);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);

        final var layout = new GridPane();
        layout.setHgap(10);
        layout.setVgap(10);
        layout.setPadding(new Insets(10, 10, 10, 10));

        this.btnCurrent = new RadioButton(
                Messages.SelectBranchForCommitDialog_CurrentButton);
        layout.add(this.btnCurrent, 0, 0);
        this.lblCurrent = new Label();
        layout.add(this.lblCurrent, 1, 0);
        this.btnNew = new RadioButton(
                Messages.SelectBranchForCommitDialog_NewButton);
        layout.add(this.btnNew, 0, 1);
        this.textNew = new TextField();
        layout.add(this.textNew, 1, 1);

        if (null != this.branch)
        {
            this.btnCurrent.setSelected(true);
            this.lblCurrent.setText(this.branch.getBranchName());
            this.textNew.setDisable(true);
        }
        else
        {
            this.btnCurrent.setDisable(true);
            this.lblCurrent.setDisable(true);
            this.btnNew.setSelected(true);
            this.textNew.setText("trunk");//$NON-NLS-1$
            // TODO
            // this.textNew.setSelection(0, this.textNew.getText().length());
            // this.textNew.setFocus();
        }

        final var group = new ToggleGroup();
        this.btnCurrent.setToggleGroup(group);
        this.btnNew.setToggleGroup(group);
        group.selectedToggleProperty().addListener((toggle) -> {
            // called whenever the state changes, i.e. also when btnNew is
            // selected.
            if (this.btnCurrent.isSelected())
            {
                this.textNew.setDisable(true);
                getDialogPane().lookupButton(ButtonType.OK).setDisable(false);
            }
            else
            {
                SelectBranchForCommitDialog.this.textNew.setDisable(false);
                getDialogPane().lookupButton(ButtonType.OK)
                        .setDisable(SelectBranchForCommitDialog.this.textNew
                                .getText().isEmpty());
            }
        });

        this.textNew.setOnKeyTyped((KeyEvent e) -> {
            getDialogPane().lookupButton(ButtonType.OK)
                    .setDisable(this.textNew.getText().isEmpty());
        });

        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    private Optional<String> buttonPressed(ButtonType button)
    {
        if (ButtonType.OK != button) {
            return null;
        }
        if (this.btnNew.isSelected())
        {
            return Optional.of(this.textNew.getText());
        }
        else
        {
            return Optional.empty();
        }
    }
}
