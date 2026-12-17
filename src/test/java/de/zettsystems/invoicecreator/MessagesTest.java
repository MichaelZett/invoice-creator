package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.InvoiceProblem;
import de.zettsystems.einvoice.Unit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MessagesTest {
    private final Locale original = Messages.locale();

    @AfterEach
    void restoreLocale() {
        Messages.setLocale(original);
    }

    @Test
    void everyTextExistsInBothLanguages() {
        ResourceBundle german = ResourceBundle.getBundle("messages", Locale.GERMAN);
        ResourceBundle english = ResourceBundle.getBundle("messages", Locale.ENGLISH);

        assertThat(german.keySet()).isEqualTo(english.keySet());
        assertThat(german.keySet()).isNotEmpty().allSatisfy(key -> {
            assertThat(german.getString(key)).isNotBlank();
            assertThat(english.getString(key)).isNotBlank();
        });
    }

    @Test
    void everyChoiceAndEveryProblemHasAText() {
        Stream<String> keys = Stream.of(
                Arrays.stream(InvoiceProblem.values()).map(problem -> "problem." + problem),
                Arrays.stream(Unit.values()).map(unit -> "unit." + unit),
                Arrays.stream(Taxation.values()).map(taxation -> "taxation." + taxation)).flatMap(all -> all);

        assertThat(keys).isNotEmpty().allSatisfy(key -> assertThat(Messages.get(key)).isNotBlank());
    }

    @Test
    void languageFollowsTheSystemAndCanBeSwitched() {
        assertThat(Messages.fromSystem(Locale.of("de", "AT"))).isEqualTo(Locale.GERMAN);
        assertThat(Messages.fromSystem(Locale.FRANCE)).isEqualTo(Locale.ENGLISH);

        Messages.setLocale(Locale.GERMAN);
        assertThat(Messages.get("summary.net", "1 €")).isEqualTo("Summe netto: 1 €");
        Messages.setLocale(Locale.ENGLISH);
        assertThat(Messages.get("summary.net", "1 €")).isEqualTo("Net total: 1 €");
    }
}
