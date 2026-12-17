package de.zettsystems.invoicecreator;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.io.IOException;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** The user's own data and settings. */
final class ProfilePanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient AddressFields address = new AddressFields();
    private final JTextField taxNumber = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField vatId = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField iban = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField bic = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField numberPattern = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField paymentTerm = new JTextField(Ui.FIELD_COLUMNS);
    private final EnumBox<Taxation> taxation = new EnumBox<>(Taxation.class, "taxation");
    private final transient MainWindow window;

    ProfilePanel(Ui ui, MainWindow window) {
        super(new BorderLayout());
        this.window = window;
        List<JComponent> fields = new ArrayList<>(address.fields());
        fields.addAll(List.of(taxNumber, vatId, iban, bic, numberPattern, paymentTerm, taxation));
        List<String> labels = Stream.concat(AddressFields.LABELS.stream(), Stream.of("label.taxNumber", "label.vatId",
                "label.iban", "label.bic", "label.numberPattern", "label.paymentTerm", "label.defaultTaxation")).toList();
        JPanel form = new JPanel(new BorderLayout());
        form.add(ui.form(labels, fields), BorderLayout.NORTH);
        form.add(Ui.row(ui.label("hint.numberPattern")), BorderLayout.CENTER);
        add(new JScrollPane(Ui.padded(form)), BorderLayout.CENTER);
        add(Ui.row(ui.button("button.save", this, this::save)), BorderLayout.SOUTH);
    }

    void reload() throws IOException {
        Profile profile = window.data().loadProfile();
        address.show(profile.address());
        taxNumber.setText(profile.taxNumber());
        vatId.setText(profile.vatId());
        iban.setText(profile.iban());
        bic.setText(profile.bic());
        numberPattern.setText(profile.numberPattern());
        paymentTerm.setText(String.valueOf(profile.paymentTermDays()));
        taxation.setSelectedItem(profile.taxation());
    }

    private void save() throws IOException {
        Profile profile = new Profile(address.read(), taxNumber.getText().trim(), vatId.getText().trim(), iban.getText().trim(),
                bic.getText().trim(), new NumberPattern(numberPattern.getText()).text(),
                UserInput.positive(paymentTerm.getText(), "label.paymentTerm"), taxation.selected());
        window.data().saveProfile(profile);
        window.dataChanged();
        Ui.info(this, Messages.get("dialog.saved"));
    }
}
