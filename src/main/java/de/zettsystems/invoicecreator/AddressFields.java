package de.zettsystems.invoicecreator;

import javax.swing.JTextField;
import java.util.List;

/** Input fields for an address, used for the user and for customers. */
final class AddressFields {
    static final List<String> LABELS = List.of("label.name", "label.additionalLine", "label.street",
            "label.postalCode", "label.city", "label.country");

    private final JTextField name = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField additionalLine = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField street = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField postalCode = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField city = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField country = new JTextField(Ui.FIELD_COLUMNS);

    List<JTextField> fields() {
        return List.of(name, additionalLine, street, postalCode, city, country);
    }

    void show(PostalAddress address) {
        name.setText(address.name());
        additionalLine.setText(address.additionalLine());
        street.setText(address.street());
        postalCode.setText(address.postalCode());
        city.setText(address.city());
        country.setText(address.country());
    }

    PostalAddress read() {
        return new PostalAddress(name.getText().trim(), additionalLine.getText().trim(), street.getText().trim(),
                postalCode.getText().trim(), city.getText().trim(), country.getText().trim());
    }
}
