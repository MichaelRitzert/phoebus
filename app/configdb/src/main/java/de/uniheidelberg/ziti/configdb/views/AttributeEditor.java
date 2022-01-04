package de.uniheidelberg.ziti.configdb.views;

import java.util.Map;
import java.util.stream.Collectors;

import de.uniheidelberg.ziti.configdb.models.Attribute;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener.Change;
import javafx.collections.ObservableList;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;

public class AttributeEditor extends Group
{
    private Button bAdd;
    private Button bDel;
    private Button bEdit;
    private TableView<Attribute> attrTable;
    private final ObservableList<Attribute> attributes;

    public AttributeEditor(Map<String, String> data)
    {
        super();
        var tmplist = data.entrySet().stream().map(e -> {
            return new Attribute(e.getKey(), e.getValue());
        }).collect(Collectors.toList());
        this.attributes = FXCollections.observableList(tmplist);
        createWidgets();
    }

    protected void addAttribute()
    {
        final var result = new EditAttributeDialog().showAndWait();
        if (result.isPresent())
        {
            this.attributes
                    .add(new Attribute(result.get().name, result.get().value));
        }
    }

    private void createWidgets()
    {
        final var layout = new GridPane();

        layout.add(new Label("Attributes"), 0, 0);

        this.bAdd = new Button("Add");
        layout.add(this.bAdd, 1, 0);
        this.bAdd.setOnAction(e -> {
            addAttribute();
        });
        this.bEdit = new Button("Edit");
        layout.add(this.bEdit, 2, 0);
        this.bEdit.setDisable(true);
        this.bEdit.setOnAction(e -> {
            editAttribute();
        });

        this.bDel = new Button("Delete");
        layout.add(this.bDel, 3, 0);
        this.bDel.setOnAction(e -> {
            delAttribute();
        });
        // no attribute selected => start disabled
        this.bDel.setDisable(true);

        this.attrTable = new TableView<>();
        layout.add(this.attrTable, 0, 1, 4, 1);

        final var col1 = new TableColumn<Attribute, String>("Name");
        this.attrTable.getColumns().add(col1);
        col1.setPrefWidth(100);
        col1.setCellValueFactory(
                attr -> new SimpleStringProperty(attr.getValue().name));

        final var col2 = new TableColumn<Attribute, String>("Value");
        this.attrTable.getColumns().add(col2);
        col2.setPrefWidth(100);
        col2.setCellValueFactory(
                attr -> new SimpleStringProperty(attr.getValue().value));

        this.attrTable.setItems(this.attributes);
        this.attrTable.getSelectionModel().getSelectedItems()
                .addListener((Change<? extends Attribute> change) -> {
                    final var empty = this.attrTable.getSelectionModel()
                            .isEmpty();
                    this.bDel.setDisable(empty);
                    this.bEdit.setDisable(empty);
                });
        getChildren().add(layout);
    }

    protected void delAttribute()
    {
        final var sel = this.attrTable.getSelectionModel().getSelectedItem();
        this.attributes.removeIf(a -> {
            return a.name.equals(sel.name);
        });
    }

    protected void editAttribute()
    {
        final var n = this.attrTable.getSelectionModel().getSelectedItem();

        final var result = new EditAttributeDialog(n.name, n.value)
                .showAndWait();
        if (result.isEmpty())
        {
            return;
        }
        this.attributes.removeIf(a -> {
            return a.name.equals(n.name);
        });
        this.attributes.add(result.get());
    }

    void renameAttribute(final String from, final String to)
    {
        this.attributes.forEach(attr -> {
            if (attr.name.equals(from))
            {
                attr.name = to;
            }
        });
        this.attrTable.refresh();
    }

    void updateAttribute(final String name, final String newValue)
    {
        this.attributes.forEach(attr -> {
            if (attr.name.equals(name))
            {
                attr.value = newValue;
            }
        });
        this.attrTable.refresh();
    }
}
