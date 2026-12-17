package de.zettsystems.invoicecreator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SmallPartsTest {
    private final Locale original = Messages.locale();
    private final Preferences preferences = Preferences.userRoot().node("de/zettsystems/invoicecreator-test");

    @BeforeEach
    void useGerman() {
        Messages.setLocale(Locale.GERMAN);
    }

    @AfterEach
    void restore() throws BackingStoreException {
        Messages.setLocale(original);
        preferences.removeNode();
    }

    @Test
    void settingsRememberFolderAndLanguage() {
        Settings settings = new Settings(preferences);
        assertThat(settings.folder()).isEqualTo(Path.of(System.getProperty("user.home"), "Invoice-Creator"));
        assertThat(settings.language()).isEqualTo(Messages.fromSystem(Locale.getDefault()));

        Path folder = Path.of("data").toAbsolutePath();
        settings.setFolder(folder);
        settings.setLanguage(Locale.ENGLISH);

        assertThat(new Settings(preferences).folder()).isEqualTo(folder);
        assertThat(new Settings(preferences).language()).isEqualTo(Locale.ENGLISH);
    }

    @Test
    void tableShowsItemsAndTheirSum() {
        ItemTableModel table = new ItemTableModel();
        Item smallBusiness = new Item("Buch", "", Samples.ITEM.quantity(), Samples.ITEM.unit(), Samples.ITEM.unitPrice(),
                Taxation.SMALL_BUSINESS, Samples.ITEM.vatPercent(), "");
        table.setItems(List.of(Samples.ITEM));
        table.add(smallBusiness);

        assertThat(row(table, 0)).containsExactly("Entwicklung", "8 Stunden", "75 €", "19 %", "600,00 €");
        assertThat(row(table, 1)).contains("Kleinunternehmer (§ 19 UStG)");
        assertThat(table.getColumnName(0)).isEqualTo("Leistung");
        assertThat(table.netTotal()).isEqualTo("1200.00");

        table.replace(0, smallBusiness);
        table.remove(1);
        assertThat(table.items()).containsExactly(smallBusiness);
        assertThat(table.getRowCount()).isEqualTo(1);
    }

    /** The sum below the table depends on these events. */
    @Test
    void everyChangeOfTheItemsIsAnnounced() {
        ItemTableModel table = new ItemTableModel();
        List<Integer> sizes = new ArrayList<>();
        table.addTableModelListener(_ -> sizes.add(table.getRowCount()));

        table.setItems(List.of(Samples.ITEM, Samples.ITEM));
        table.add(Samples.ITEM);
        table.replace(0, Samples.ITEM);
        table.remove(0);
        table.setItems(List.of(Samples.ITEM));

        assertThat(sizes).containsExactly(2, 3, 3, 2, 1);
    }

    @Test
    void versionIsKnown() {
        assertThat(AppVersion.get()).matches("\\d+\\.\\d+\\.\\d+(-SNAPSHOT)?");
    }

    @Test
    void paymentTermIsNotNegative() {
        assertThatExceptionOfType(InputException.class)
                .isThrownBy(() -> new Profile(PostalAddress.EMPTY, "", "", "", "", NumberPattern.DEFAULT, -1, Taxation.STANDARD));
    }

    private static List<Object> row(ItemTableModel table, int row) {
        return IntStream.range(0, table.getColumnCount()).mapToObj(column -> table.getValueAt(row, column)).toList();
    }
}
