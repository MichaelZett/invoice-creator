package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;
import de.zettsystems.einvoice.Vat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class FormsTest {

    @Test
    void itemIsReadFromTheForm() {
        assertThat(new ItemInput(" Entwicklung ", "Test\nEinführung\n", "8", Unit.HOUR, "75", Taxation.STANDARD, "19", "ignored").toItem())
                .isEqualTo(Samples.ITEM);
    }

    @Test
    void taxationDecidesWhichFieldsCount() {
        assertThat(vat(Taxation.STANDARD)).isEqualTo(Vat.percent(7));
        assertThat(vat(Taxation.SMALL_BUSINESS)).isEqualTo(Vat.smallBusiness());
        assertThat(vat(Taxation.REVERSE_CHARGE)).isEqualTo(Vat.reverseCharge());
        assertThat(vat(Taxation.EXEMPT)).isEqualTo(Vat.exempt("§ 4 UStG"));
        assertThat(new ItemInput("a", "", "1", Unit.DAY, "1", Taxation.SMALL_BUSINESS, "no number", "").toItem().vatPercent()).isZero();
    }

    @Test
    void invalidItemIsRefusedWithTheReason() {
        ItemInput nameless = new ItemInput(" ", "", "1", Unit.HOUR, "1", Taxation.STANDARD, "19", "");
        ItemInput withoutReason = new ItemInput("a", "", "1", Unit.HOUR, "1", Taxation.EXEMPT, "", " ");

        assertThatExceptionOfType(InputException.class).isThrownBy(nameless::toItem)
                .withMessage(Messages.get("problem.ITEM_NAME_MISSING"));
        assertThatExceptionOfType(InputException.class).isThrownBy(withoutReason::toItem)
                .withMessage(Messages.get("problem.ITEM_EXEMPTION_REASON_MISSING"));
    }

    @Test
    void draftIsReadFromTheForm() {
        assertThat(Forms.draft(Optional.of(Samples.CUSTOMER), "3.2.2026", "14.1.2026", "2.2.2026", List.of(Samples.ITEM), "Danke!\n"))
                .isEqualTo(Samples.draft("BG", Samples.ITEM));
    }

    @Test
    void draftNeedsACustomer() {
        List<Item> items = List.of();

        assertThatExceptionOfType(InputException.class)
                .isThrownBy(() -> Forms.draft(Optional.empty(), "3.2.2026", "3.2.2026", "3.2.2026", items, ""))
                .withMessage(Messages.get("error.customerMissing"));
    }

    @Test
    void customersAreAddedReplacedAndSorted() {
        List<Customer> both = Forms.withCustomer(List.of(Samples.CUSTOMER), Optional.empty(), Samples.AUSTRIAN);
        assertThat(both).containsExactly(Samples.AUSTRIAN, Samples.CUSTOMER);

        Customer renamed = new Customer("BX", Samples.CUSTOMER.address(), "");
        assertThat(Forms.withCustomer(both, Optional.of("BG"), renamed)).containsExactly(Samples.AUSTRIAN, renamed);
        assertThat(Samples.CUSTOMER).hasToString("Beispiel GmbH (BG)");
    }

    @Test
    void customersNeedNameAndUniqueCode() {
        List<Customer> customers = List.of(Samples.CUSTOMER, Samples.AUSTRIAN);

        refuse(customers, Optional.empty(), new Customer("bg", Samples.AUSTRIAN.address(), ""), Messages.get("error.codeUsed", "bg"));
        refuse(customers, Optional.of("AG"), new Customer("BG", Samples.AUSTRIAN.address(), ""), Messages.get("error.codeUsed", "BG"));
        refuse(customers, Optional.empty(), new Customer(" ", Samples.AUSTRIAN.address(), ""), Messages.get("error.codeMissing"));
        refuse(customers, Optional.empty(), new Customer("X", PostalAddress.EMPTY, ""), Messages.get("error.nameMissing"));
    }

    private static void refuse(List<Customer> customers, Optional<String> edited, Customer customer, String message) {
        assertThatExceptionOfType(InputException.class)
                .isThrownBy(() -> Forms.withCustomer(customers, edited, customer)).withMessage(message);
    }

    private static Vat vat(Taxation taxation) {
        Item item = new ItemInput("a", "", "1", Unit.PIECE, "1", taxation, "7", "§ 4 UStG").toItem();
        assertThat(item.unitPrice()).isEqualTo(BigDecimal.ONE);
        return item.toLineItem().vat();
    }
}
