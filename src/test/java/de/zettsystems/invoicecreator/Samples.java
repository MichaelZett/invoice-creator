package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

/** Invented data. */
final class Samples {
    static final LocalDate ISSUE_DATE = LocalDate.of(2026, Month.FEBRUARY, 3);
    static final Profile PROFILE = new Profile(new PostalAddress("Max Mustermann", "", "Musterstraße 1", "10115", "Berlin", "DE"),
            "12/345/67890", "DE123456789", "DE89 3704 0044 0532 0130 00", "", "{YYYY}-{CODE}-{NNN}", 14, Taxation.STANDARD);
    static final Customer CUSTOMER = new Customer("BG",
            new PostalAddress("Beispiel GmbH", "", "Beispielweg 2", "20095", "Hamburg", "DE"), "");
    static final Customer AUSTRIAN = new Customer("AG",
            new PostalAddress("Anderswo AG", "Einkauf", "Ringstraße 3", "1010", "Wien", "AT"), "ATU12345678");
    static final Item ITEM = new Item("Entwicklung", "Test\nEinführung", new BigDecimal("8"), Unit.HOUR, new BigDecimal("75"),
            Taxation.STANDARD, new BigDecimal("19"), "");

    private Samples() {
    }

    static Draft draft(String customerCode, Item... items) {
        return new Draft(customerCode, ISSUE_DATE, ISSUE_DATE.minusDays(20), ISSUE_DATE.minusDays(1), List.of(items), "Danke!");
    }
}
