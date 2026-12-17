package de.zettsystems.invoicecreator;

import javax.swing.JComboBox;
import java.io.Serial;

/** Drop-down list for an enum whose texts are found under {@code prefix.CONSTANT}. */
final class EnumBox<E extends Enum<E>> extends JComboBox<E> {
    @Serial
    private static final long serialVersionUID = 1L;

    EnumBox(Class<E> type, String prefix) {
        super(type.getEnumConstants());
        setRenderer(Ui.showing(value -> Messages.get(prefix + "." + value)));
    }

    E selected() {
        return getItemAt(getSelectedIndex());
    }
}
