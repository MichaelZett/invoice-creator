package de.zettsystems.invoicecreator;

import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.io.IOException;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** List of customers with a form to edit them. */
final class CustomersPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int LIST_WIDTH = 240;

    private final DefaultListModel<Customer> model = new DefaultListModel<>();
    private final JList<Customer> list = new JList<>(model);
    private final JTextField code = new JTextField(Ui.FIELD_COLUMNS);
    private final transient AddressFields address = new AddressFields();
    private final JTextField vatId = new JTextField(Ui.FIELD_COLUMNS);
    private final transient MainWindow window;

    CustomersPanel(Ui ui, MainWindow window) {
        super(new BorderLayout());
        this.window = window;
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(_ -> showSelected());

        List<JComponent> fields = new ArrayList<>(List.of(code));
        fields.addAll(address.fields());
        fields.add(vatId);
        List<String> labels = new ArrayList<>(List.of("label.code"));
        labels.addAll(AddressFields.LABELS);
        labels.add("label.buyerVatId");
        JPanel form = new JPanel(new BorderLayout());
        form.add(ui.form(labels, fields), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(list), new JScrollPane(Ui.padded(form)));
        split.setDividerLocation(LIST_WIDTH);
        add(split, BorderLayout.CENTER);
        add(Ui.row(ui.button("button.newCustomer", this, this::startNew), ui.button("button.save", this, this::save),
                ui.button("button.delete", this, this::delete)), BorderLayout.SOUTH);
        showSelected();
    }

    void reload() throws IOException {
        model.clear();
        model.addAll(window.data().loadCustomers());
    }

    private Optional<Customer> selected() {
        return Optional.ofNullable(list.getSelectedValue());
    }

    private void showSelected() {
        Customer customer = selected().orElse(Customer.EMPTY);
        code.setText(customer.code());
        address.show(customer.address());
        vatId.setText(customer.vatId());
    }

    private void startNew() {
        list.clearSelection();
        showSelected();
        code.requestFocusInWindow();
    }

    private void save() throws IOException {
        Customer customer = new Customer(code.getText(), address.read(), vatId.getText().trim());
        window.data().saveCustomers(Forms.withCustomer(window.data().loadCustomers(), selected().map(Customer::code), customer));
        window.dataChanged();
        list.setSelectedValue(customer, true);
    }

    private void delete() throws IOException {
        Optional<Customer> customer = selected();
        if (customer.isPresent() && Ui.confirm(this, Messages.get("confirm.deleteCustomer", customer.get()))) {
            window.data().saveCustomers(window.data().loadCustomers().stream().filter(c -> !c.equals(customer.get())).toList());
            window.dataChanged();
        }
    }
}
