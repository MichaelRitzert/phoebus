package de.uniheidelberg.ziti.configdb.views;

import de.uniheidelberg.ziti.configdb.Messages;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

public class GetCommitTextDialog extends Dialog<String>
{
    TextField textComment;

    public GetCommitTextDialog()
    {
        super();

        setTitle(Messages.GetCommitTextDialog_Title);
        setHeaderText(Messages.GetCommitTextDialog_Message);
        getDialogPane().getButtonTypes().addAll(ButtonType.OK,
                ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.OK).setDisable(true);

        final var layout = new GridPane();
        layout.setHgap(10);
        layout.setVgap(10);
        layout.setPadding(new Insets(10, 10, 10, 10));

        layout.add(new Label(Messages.GetCommitTextDialog_CommentLabel), 0, 0);
        this.textComment = new TextField();
        layout.add(this.textComment, 1, 0);
        this.textComment.setOnKeyTyped((KeyEvent e) -> {
            getDialogPane().lookupButton(ButtonType.OK)
                    .setDisable(this.textComment.getText().isEmpty());
        });
        getDialogPane().setContent(layout);
        setResultConverter(this::buttonPressed);
    }

    private String buttonPressed(ButtonType button)
    {
        if (ButtonType.OK != button) {
            return null;
        }
        return this.textComment.getText()   ;
    }
}
