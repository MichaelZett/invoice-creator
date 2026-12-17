package de.zettsystems.invoicecreator;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.nio.file.Path;

/** Starts the program. An optional argument names the data folder. */
public final class InvoiceCreator {
    private InvoiceCreator() {
    }

    static void main(String[] args) {
        Settings settings = Settings.ofUser();
        if (args.length > 0) {
            settings.setFolder(Path.of(args[0]));
        }
        Messages.setLocale(settings.language());
        SwingUtilities.invokeLater(() -> {
            useSystemLook();
            new MainWindow(settings).show();
        });
    }

    private static void useSystemLook() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException _) {
            // The default look works as well.
        }
    }
}
