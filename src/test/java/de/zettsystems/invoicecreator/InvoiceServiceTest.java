package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.EInvoiceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class InvoiceServiceTest {
    private static final Draft DRAFT = Samples.draft("BG", Samples.ITEM);

    @TempDir
    private Path folder;
    private DataFolder data;
    private InvoiceService service;

    @BeforeEach
    void setUp() throws IOException {
        data = new DataFolder(folder);
        data.saveProfile(Samples.PROFILE);
        data.saveCustomers(List.of(Samples.CUSTOMER, Samples.AUSTRIAN));
        service = new InvoiceService(data);
    }

    @Test
    void issuedInvoiceIsValidAndUsesUpItsNumber() throws IOException {
        Path file = service.issue(DRAFT, service.nextRunningNumber(DRAFT));

        assertThat(file).isEqualTo(folder.resolve("invoices").resolve("2026-02-03_Rechnung_2026-BG-001.pdf"));
        assertThat(EInvoiceValidator.findings(Files.readAllBytes(file))).isEmpty();
        assertThat(data.loadCounters()).isEqualTo(Map.of("2026-BG-{NNN}", 1));
        assertThat(data.loadDraft()).contains(DRAFT);
        assertThat(service.nextRunningNumber(DRAFT)).isEqualTo(2);
        assertThat(service.nextRunningNumber(Samples.draft("AG", Samples.ITEM))).isEqualTo(1);
    }

    @Test
    void invoiceTakesOverAllData() throws IOException {
        var invoice = service.invoice(DRAFT, 12);

        assertThat(invoice.number()).isEqualTo("2026-BG-012");
        assertThat(invoice.paymentReference()).isEqualTo("Rechnung 2026-BG-012");
        assertThat(invoice.dueDate()).isEqualTo(Samples.ISSUE_DATE.plusDays(14));
        assertThat(invoice.period().start()).isEqualTo(DRAFT.periodStart());
        assertThat(invoice.period().end()).isEqualTo(DRAFT.periodEnd());
        assertThat(invoice.grossTotal()).isEqualTo("714.00");
        assertThat(invoice.notes()).containsExactly("Danke!");
        assertThat(invoice.buyer().address().name()).isEqualTo("Beispiel GmbH");
        assertThat(invoice.problems()).isEmpty();
    }

    @Test
    void usedNumbersAreRefused() throws IOException {
        data.saveCounters(Map.of("2026-BG-{NNN}", 5));

        assertThat(service.nextRunningNumber(DRAFT)).isEqualTo(6);
        assertThatExceptionOfType(InputException.class).isThrownBy(() -> service.issue(DRAFT, 5))
                .withMessage(Messages.get("error.numberUsed", 5));
        assertThat(folder.resolve("invoices")).doesNotExist();
    }

    @Test
    void incompleteInvoiceIsNotIssued() throws IOException {
        data.saveProfile(Profile.EMPTY);
        Draft empty = Samples.draft("BG");

        assertThatExceptionOfType(InputException.class).isThrownBy(() -> service.issue(empty, 1))
                .withMessageContaining(Messages.get("problem.IBAN_INVALID"))
                .withMessageContaining(Messages.get("problem.ITEMS_MISSING"));
        assertThatExceptionOfType(InputException.class).isThrownBy(() -> service.writePreview(empty, 1));
        assertThat(data.loadCounters()).isEmpty();
        assertThat(data.loadDraft()).isEmpty();
    }

    @Test
    void numberStaysFreeIfTheFileCannotBeStored() throws IOException {
        data.saveInvoice("2026-02-03_Rechnung_2026-BG-001.pdf", new byte[0]);

        assertThatExceptionOfType(FileAlreadyExistsException.class).isThrownBy(() -> service.issue(DRAFT, 1));
        assertThat(data.loadCounters()).isEmpty();
    }

    @Test
    void previewUsesNoNumber() throws IOException {
        assertThat(service.writePreview(DRAFT, 1)).isNotEmptyFile();

        assertThat(data.loadCounters()).isEmpty();
        assertThat(folder.resolve("invoices")).doesNotExist();
    }

    @Test
    void unknownCustomerIsRefused() {
        Draft draft = Samples.draft("XX", Samples.ITEM);

        assertThatExceptionOfType(InputException.class).isThrownBy(() -> service.nextRunningNumber(draft))
                .withMessage(Messages.get("error.customerMissing"));
    }

    @ParameterizedTest
    @CsvSource({
            "{YYYY}-{NNN}, 2026-001",
            "{YY} - {CODE} - {NNN}, 26BG001",
            "RE/{YY}: {NNN}, RE-26-001"})
    void fileNameHasNoForbiddenCharacters(String pattern, String expected) throws IOException {
        data.saveProfile(new Profile(Samples.PROFILE.address(), "1", "", Samples.PROFILE.iban(), "", pattern, 0, Taxation.STANDARD));

        assertThat(InvoiceService.fileName(service.invoice(DRAFT, 1))).isEqualTo("2026-02-03_Rechnung_" + expected + ".pdf");
    }
}
