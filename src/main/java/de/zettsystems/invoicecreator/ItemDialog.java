package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Asks for one item. */
final class ItemDialog {
    private static final int DESCRIPTION_ROWS = 5;
    private static final BigDecimal USUAL_RATE = BigDecimal.valueOf(19);

    private final JDialog dialog;
    private final JTextField name = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextArea description = new JTextArea(DESCRIPTION_ROWS, Ui.FIELD_COLUMNS);
    private final JTextField quantity = new JTextField(Ui.FIELD_COLUMNS);
    private final EnumBox<Unit> unit = new EnumBox<>(Unit.class, "unit");
    private final JTextField unitPrice = new JTextField(Ui.FIELD_COLUMNS);
    private final EnumBox<Taxation> taxation = new EnumBox<>(Taxation.class, "taxation");
    private final JTextField vatPercent = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField exemptionReason = new JTextField(Ui.FIELD_COLUMNS);
    private Optional<Item> result = Optional.empty();

    private ItemDialog(Window owner, Item item) {
        dialog = new JDialog(owner, Messages.get("dialog.item"), Dialog.ModalityType.APPLICATION_MODAL);
        fill(item);
        taxation.addActionListener(_ -> enableFields());
        enableFields();

        Ui ui = new Ui();
        JPanel content = Ui.padded(new JPanel(new BorderLayout()));
        content.add(ui.form(List.of("label.itemName", "label.description", "label.quantity", "label.unit", "label.unitPrice",
                        "label.taxation", "label.vatPercent", "label.exemptionReason"),
                List.of(name, Ui.scrollable(description), quantity, unit, unitPrice, taxation, vatPercent, exemptionReason)),
                BorderLayout.CENTER);
        JButton ok = ui.button("button.ok", dialog, this::accept);
        content.add(Ui.row(ok, ui.button("button.cancel", dialog, dialog::dispose)), BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    static Optional<Item> ask(Window owner, Item item) {
        ItemDialog itemDialog = new ItemDialog(owner, item);
        itemDialog.dialog.setVisible(true);
        return itemDialog.result;
    }

    static Item template(Taxation taxation) {
        return new Item("", "", BigDecimal.ONE, Unit.HOUR, BigDecimal.ZERO, taxation, USUAL_RATE, "");
    }

    private void fill(Item item) {
        name.setText(item.name());
        description.setText(item.description());
        quantity.setText(UserInput.show(item.quantity()));
        unit.setSelectedItem(item.unit());
        unitPrice.setText(UserInput.show(item.unitPrice()));
        taxation.setSelectedItem(item.taxation());
        vatPercent.setText(UserInput.show(item.taxation() == Taxation.STANDARD ? item.vatPercent() : USUAL_RATE));
        exemptionReason.setText(item.exemptionReason());
    }

    private void enableFields() {
        vatPercent.setEnabled(taxation.selected() == Taxation.STANDARD);
        exemptionReason.setEnabled(taxation.selected() == Taxation.EXEMPT);
    }

    private void accept() {
        result = Optional.of(new ItemInput(name.getText(), description.getText(), quantity.getText(), unit.selected(),
                unitPrice.getText(), taxation.selected(), vatPercent.getText(), exemptionReason.getText()).toItem());
        dialog.dispose();
    }
}
