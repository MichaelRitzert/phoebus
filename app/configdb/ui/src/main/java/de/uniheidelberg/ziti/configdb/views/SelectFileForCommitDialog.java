package de.uniheidelberg.ziti.configdb.views;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import de.uniheidelberg.ziti.configdb.Messages;
import de.uniheidelberg.ziti.configdb.models.DBFileInfo;
import de.uniheidelberg.ziti.configdb.models.NewFileInfo;

public class SelectFileForCommitDialog extends Dialog<NewFileInfo>
{
    private RadioButton btnCurrent;
    private RadioButton btnNew;
    private final DBFileInfo file;
    private Label lblCurrent;

    TextField textComment;
    TextField textNew;

    public SelectFileForCommitDialog(final DBFileInfo file)
    {
        super();
        this.file = file;

        setTitle(Messages.SelectFileForCommitDialog_Title);
        setHeaderText(Messages.SelectFileForCommitDialog_Message);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);

        if (null == this.file)
        {
            getDialogPane().lookupButton(ButtonType.OK).setDisable(true);
        }

        final var layout = new GridPane();
        layout.setHgap(10);
        layout.setVgap(10);
        layout.setPadding(new Insets(10, 10, 10, 10));

        this.btnCurrent = new RadioButton(
                Messages.SelectFileForCommitDialog_CurrentButton);
        layout.add(this.btnCurrent, 0, 0);
        this.lblCurrent = new Label();
        layout.add(this.lblCurrent, 1, 0);

        this.btnNew = new RadioButton(
                Messages.SelectFileForCommitDialog_NewButton);
        layout.add(this.btnNew, 0, 1);
        this.textNew = new TextField();
        layout.add(this.textNew, 1, 1);

        layout.add(
                new Label(Messages.SelectFileForCommitDialog_DescriptionLabel),
                0, 2);
        this.textComment = new TextField();
        layout.add(this.textComment, 1, 2);

        final var group = new ToggleGroup();
        this.btnCurrent.setToggleGroup(group);
        this.btnNew.setToggleGroup(group);
        if (null != this.file)
        {
            this.btnCurrent.setSelected(true);
            this.lblCurrent.setText(this.file.getFileName());
            this.textNew.setDisable(true);
            this.textComment.setDisable(true);
        }
        else
        {
            this.btnCurrent.setDisable(true);
            this.lblCurrent.setDisable(true);
            this.btnNew.setSelected(true);
            // this.textNew.setFocus(); TODO
        }

        group.selectedToggleProperty().addListener((toggle) -> {
            if (SelectFileForCommitDialog.this.btnCurrent.isSelected())
            {
                SelectFileForCommitDialog.this.textNew.setDisable(true);
                SelectFileForCommitDialog.this.textComment.setDisable(true);
                getDialogPane().lookupButton(ButtonType.OK).setDisable(false);
            }
            else
            {
                SelectFileForCommitDialog.this.textNew.setDisable(false);
                SelectFileForCommitDialog.this.textComment.setDisable(false);
                getDialogPane().lookupButton(ButtonType.OK)
                        .setDisable(SelectFileForCommitDialog.this.textNew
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

    private NewFileInfo buttonPressed(ButtonType button)
    {
        if (ButtonType.OK != button) {
            return null;
        }
        var result = new NewFileInfo(this.btnNew.isSelected(),
                this.textNew.getText(), this.textComment.getText());
        return result;
    }
}
