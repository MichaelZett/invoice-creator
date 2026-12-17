package de.zettsystems.invoicecreator;

import javax.swing.table.AbstractTableModel;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** The items of the invoice as a table. */
final class ItemTableModel extends AbstractTableModel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final List<String> COLUMNS =
            List.of("label.itemName", "label.quantity", "label.unitPrice", "label.taxation", "label.amount");

    private final ArrayList<Item> items = new ArrayList<>();

    List<Item> items() {
        return List.copyOf(items);
    }

    void setItems(List<Item> newItems) {
        items.clear();
        items.addAll(newItems);
        fireTableDataChanged();
    }

    void add(Item item) {
        items.add(item);
        fireTableDataChanged();
    }

    void replace(int row, Item item) {
        items.set(row, item);
        fireTableDataChanged();
    }

    void remove(int row) {
        items.remove(row);
        fireTableDataChanged();
    }

    BigDecimal netTotal() {
        return items.stream().map(item -> item.toLineItem().netAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public int getRowCount() {
        return items.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.size();
    }

    @Override
    public String getColumnName(int column) {
        return Messages.get(COLUMNS.get(column));
    }

    @Override
    public Object getValueAt(int row, int column) {
        Item item = items.get(row);
        return switch (column) {
            case 0 -> item.name();
            case 1 -> UserInput.show(item.quantity()) + " " + Messages.get("unit." + item.unit());
            case 2 -> UserInput.show(item.unitPrice()) + " €";
            case 3 -> item.taxation() == Taxation.STANDARD
                    ? UserInput.show(item.vatPercent()) + " %" : Messages.get("taxation." + item.taxation());
            default -> UserInput.showMoney(item.toLineItem().netAmount());
        };
    }
}
