package de.zettsystems.invoicecreator;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/** Main window with one tab each for the invoice, the customers and the user's own data. */
final class MainWindow {
    private static final int WIDTH = 900;
    private static final int HEIGHT = 780;

    private final Settings settings;
    private final Ui ui = new Ui();
    private final JFrame frame = new JFrame();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel folderLabel = new JLabel();
    private final InvoicePanel invoicePanel;
    private final CustomersPanel customersPanel;
    private final ProfilePanel profilePanel;
    private DataFolder data;

    MainWindow(Settings settings) {
        this.settings = settings;
        data = new DataFolder(settings.folder());
        invoicePanel = new InvoicePanel(ui, this);
        customersPanel = new CustomersPanel(ui, this);
        profilePanel = new ProfilePanel(ui, this);
        addTab("tab.invoice", invoicePanel);
        addTab("tab.customers", customersPanel);
        addTab("tab.profile", profilePanel);
    }

    private void addTab(String titleKey, JPanel panel) {
        int index = tabs.getTabCount();
        tabs.addTab("", panel);
        ui.onRelabel(() -> tabs.setTitleAt(index, Messages.get(titleKey)));
    }

    DataFolder data() {
        return data;
    }

    void show() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(Ui.row(ui.button("button.chooseFolder", frame, this::chooseFolder),
                ui.button("button.import", frame, this::importOldData), folderLabel), BorderLayout.WEST);
        footer.add(Ui.row(ui.label("label.language"), languageBox()), BorderLayout.EAST);

        ui.onRelabel(() -> frame.setTitle(Messages.get("app.title") + " " + AppVersion.get()));
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.add(tabs, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);
        frame.setSize(WIDTH, HEIGHT);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        Ui.attempt(frame, this::reload);
    }

    /** Customers or own data have changed. */
    void dataChanged() throws IOException {
        customersPanel.reload();
        invoicePanel.reloadCustomers();
    }

    private void reload() throws IOException {
        folderLabel.setText(data.path().toString());
        profilePanel.reload();
        customersPanel.reload();
        invoicePanel.showTemplate();
        tabs.setSelectedComponent(data.isEmpty() ? profilePanel : invoicePanel);
    }

    private void chooseFolder() throws IOException {
        Optional<Path> folder = askForFolder("dialog.chooseFolder");
        if (folder.isPresent()) {
            settings.setFolder(folder.get());
            data = new DataFolder(folder.get());
            reload();
        }
    }

    private void importOldData() throws IOException {
        Optional<Path> folder = askForFolder("dialog.import");
        if (folder.isPresent()) {
            LegacyImport.find(folder.get()).orElseThrow(() -> new InputException("error.importNotFound")).copyTo(data);
            reload();
            Ui.info(frame, Messages.get("dialog.imported"));
        }
    }

    private Optional<Path> askForFolder(String titleKey) {
        JFileChooser chooser = new JFileChooser(data.path().toFile());
        chooser.setDialogTitle(Messages.get(titleKey));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        return chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile().toPath()) : Optional.empty();
    }

    private JComboBox<Locale> languageBox() {
        JComboBox<Locale> box = new JComboBox<>(Messages.SUPPORTED.toArray(new Locale[0]));
        box.setRenderer(Ui.showing(locale -> locale.getDisplayLanguage(locale)));
        box.setSelectedItem(Messages.locale());
        box.addActionListener(_ -> {
            Messages.setLocale(box.getItemAt(box.getSelectedIndex()));
            settings.setLanguage(Messages.locale());
            ui.relabel();
        });
        return box;
    }
}
