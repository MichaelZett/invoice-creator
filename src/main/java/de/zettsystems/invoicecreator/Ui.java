package de.zettsystems.invoicecreator;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.UIManager;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Building blocks shared by the windows. Remembers every text so that the language can change at any time. */
final class Ui {
    static final int FIELD_COLUMNS = 30;
    private static final int GAP = 4;
    private static final int BORDER = 12;

    private final List<Runnable> relabelActions = new ArrayList<>();

    /** An action of the user that may fail. */
    @FunctionalInterface
    interface Action {
        void run() throws IOException;
    }

    void onRelabel(Runnable action) {
        relabelActions.add(action);
        action.run();
    }

    void relabel() {
        JComponent.setDefaultLocale(Messages.locale());
        relabelActions.forEach(Runnable::run);
    }

    JLabel label(String key) {
        JLabel label = new JLabel();
        onRelabel(() -> label.setText(Messages.get(key)));
        return label;
    }

    JButton button(String key, Component parent, Action action) {
        JButton button = new JButton();
        onRelabel(() -> button.setText(Messages.get(key)));
        button.addActionListener(_ -> attempt(parent, action));
        return button;
    }

    /** One row per label and field. */
    JPanel form(List<String> labelKeys, List<? extends JComponent> fields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(GAP, GAP, GAP, GAP);
        c.anchor = GridBagConstraints.NORTHWEST;
        for (int i = 0; i < labelKeys.size(); i++) {
            JLabel label = label(labelKeys.get(i));
            label.setLabelFor(fields.get(i));
            c.gridy = i;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            panel.add(label, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fields.get(i), c);
        }
        return panel;
    }

    static JPanel row(JComponent... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JComponent component : components) {
            row.add(component);
        }
        return row;
    }

    static JPanel padded(JPanel panel) {
        panel.setBorder(BorderFactory.createEmptyBorder(BORDER, BORDER, BORDER, BORDER));
        return panel;
    }

    /** Shows all rows of the text area in the font of the other fields. */
    static JScrollPane scrollable(JTextArea text) {
        text.setFont(UIManager.getFont("TextField.font"));
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        JScrollPane pane = new JScrollPane(text);
        pane.setMinimumSize(pane.getPreferredSize());
        return pane;
    }

    static <T> ListCellRenderer<T> showing(Function<T, String> text) {
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        return (list, value, index, selected, focus) ->
                renderer.getListCellRendererComponent(list, text.apply(value), index, selected, focus);
    }

    static void attempt(Component parent, Action action) {
        try {
            action.run();
        } catch (InputException e) {
            error(parent, e.getMessage());
        } catch (IOException | RuntimeException e) {
            error(parent, Messages.get("error.unexpected", String.valueOf(e.getMessage()), e.getClass().getSimpleName()));
        }
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, Messages.get("dialog.error"), JOptionPane.ERROR_MESSAGE);
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, Messages.get("app.title"), JOptionPane.INFORMATION_MESSAGE);
    }

    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, Messages.get("app.title"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
