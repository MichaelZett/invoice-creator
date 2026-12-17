package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Invoice;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.io.Serial;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/** The invoice to create. */
final class InvoicePanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int NOTE_ROWS = 3;

    private final JComboBox<Customer> customer = new JComboBox<>();
    private final JTextField issueDate = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField periodStart = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField periodEnd = new JTextField(Ui.FIELD_COLUMNS);
    private final JTextField runningNumber = new JTextField(Ui.FIELD_COLUMNS);
    private final ItemTableModel items = new ItemTableModel();
    private final JTable table = new JTable(items);
    private final JTextArea notes = new JTextArea(NOTE_ROWS, Ui.FIELD_COLUMNS);
    private final JLabel summary = new JLabel();
    private final JButton createButton;
    private final transient MainWindow window;

    InvoicePanel(Ui ui, MainWindow window) {
        super(new BorderLayout());
        this.window = window;
        createButton = ui.button("button.create", this, this::create);

        JPanel content = Ui.padded(new JPanel(new BorderLayout()));
        content.add(ui.form(List.of("label.customer", "label.issueDate", "label.periodStart", "label.periodEnd", "label.runningNumber"),
                List.of(customer, issueDate, periodStart, periodEnd, runningNumber)), BorderLayout.NORTH);
        content.add(itemPanel(ui), BorderLayout.CENTER);
        content.add(bottomPanel(ui), BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        customer.addActionListener(_ -> suggestNumber());
        issueDate.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                suggestNumber();
            }
        });
        items.addTableModelListener(_ -> updateSummary());
        ui.onRelabel(this::updateSummary);
    }

    private JPanel itemPanel(Ui ui) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editItem();
                }
            }
        });
        ui.onRelabel(items::fireTableStructureChanged);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(Ui.row(ui.button("button.addItem", this, this::addItem), ui.button("button.editItem", this, this::editItem),
                ui.button("button.removeItem", this, this::removeItem), summary), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel bottomPanel(Ui ui) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(ui.form(List.of("label.notes"), List.of(Ui.scrollable(notes))), BorderLayout.CENTER);
        panel.add(Ui.row(ui.button("button.preview", this, this::preview), createButton,
                ui.button("button.openFolder", this, () -> open(Files.createDirectories(window.data().path())))), BorderLayout.SOUTH);
        return panel;
    }

    /** Offers the last invoice as a template, but with today's date. */
    void showTemplate() throws IOException {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Optional<Draft> last = window.data().loadDraft();
        issueDate.setText(UserInput.show(today));
        periodStart.setText(UserInput.show(last.map(Draft::periodStart).orElse(today)));
        periodEnd.setText(UserInput.show(last.map(Draft::periodEnd).orElse(today)));
        notes.setText(last.map(Draft::notes).orElse(""));
        items.setItems(last.map(Draft::items).orElse(List.of()));
        reloadCustomers();
        last.ifPresent(draft -> select(draft.customerCode()));
    }

    void reloadCustomers() throws IOException {
        Optional<Customer> before = selectedCustomer();
        customer.setModel(new DefaultComboBoxModel<>(window.data().loadCustomers().toArray(new Customer[0])));
        before.ifPresent(old -> select(old.code()));
        suggestNumber();
    }

    private void select(String code) {
        for (int i = 0; i < customer.getItemCount(); i++) {
            if (customer.getItemAt(i).code().equals(code)) {
                customer.setSelectedIndex(i);
            }
        }
    }

    private Optional<Customer> selectedCustomer() {
        return Optional.ofNullable((Customer) customer.getSelectedItem());
    }

    private Draft draft() {
        return Forms.draft(selectedCustomer(), issueDate.getText(), periodStart.getText(), periodEnd.getText(),
                items.items(), notes.getText());
    }

    private InvoiceService service() {
        return new InvoiceService(window.data());
    }

    /** Stays silent about incomplete input; creating the invoice reports it. */
    private void suggestNumber() {
        try {
            runningNumber.setText(String.valueOf(service().nextRunningNumber(draft())));
        } catch (IOException | InputException _) {
            runningNumber.setText("");
        }
    }

    private void updateSummary() {
        summary.setText(Messages.get("summary.net", UserInput.showMoney(items.netTotal())));
    }

    private void addItem() throws IOException {
        Item template = ItemDialog.template(window.data().loadProfile().taxation());
        ItemDialog.ask(SwingUtilities.getWindowAncestor(this), template).ifPresent(items::add);
    }

    private void editItem() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            ItemDialog.ask(SwingUtilities.getWindowAncestor(this), items.items().get(row)).ifPresent(item -> items.replace(row, item));
        }
    }

    private void removeItem() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            items.remove(row);
        }
    }

    private int number() {
        return UserInput.positive(runningNumber.getText(), "label.runningNumber");
    }

    private void preview() {
        Draft draft = draft();
        int number = number();
        InvoiceService service = service();
        BackgroundTask.start(this, createButton, () -> service.writePreview(draft, number), this::open);
    }

    private void create() throws IOException {
        Draft draft = draft();
        int number = number();
        InvoiceService service = service();
        Invoice invoice = service.invoice(draft, number);
        if (Ui.confirm(this, Messages.get("confirm.create", invoice.number(), invoice.buyer().address().name(),
                UserInput.showMoney(invoice.grossTotal())))) {
            BackgroundTask.start(this, createButton, () -> service.issue(draft, number), this::created);
        }
    }

    private void created(Path file) throws IOException {
        suggestNumber();
        if (Ui.confirm(this, Messages.get("dialog.created", file))) {
            open(file);
        }
    }

    private void open(Path path) throws IOException {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(path.toFile());
        } else {
            Ui.info(this, path.toString());
        }
    }
}
