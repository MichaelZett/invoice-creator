package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Month;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class LegacyImportTest {
    private static final String COMPANY = """
            company.name=Max Mustermann
            company.street=Musterstraße 1
            company.postalCode=10115
            company.city=Berlin
            company.taxNumber=12/345/67890
            bank.iban=DE89 3704 0044 0532 0130 00
            bank.bic=COBADEFFXXX
            recipient.keys=anderswo, beispiel
            recipient.beispiel.shortCode=BG
            recipient.beispiel.lines=Beispiel GmbH|Beispielweg 2|20095 Hamburg
            recipient.anderswo.shortCode=AG
            recipient.anderswo.lines=Anderswo AG|Einkauf|Weg 3|50667 Köln
            """;
    private static final String REQUEST = """
            recipientKey=beispiel
            serviceLines=Entwicklung|Test|Einführung
            hours=8
            hourlyRate=75.5
            vatRate=0.19
            periodStart=2026-01-01
            periodEnd=2026-01-31
            """;

    @TempDir
    private Path old;
    @TempDir
    private Path target;
    private DataFolder data;

    @BeforeEach
    void setUp() throws IOException {
        data = new DataFolder(target);
        write("company.properties", COMPANY);
        write("invoice-request.properties", REQUEST);
        write("invoice-counters.properties", "2025.BG=12\n2026.BG=5\nbroken=1\n");
    }

    @Test
    void everythingIsTakenOver() throws IOException {
        LegacyImport.find(old).orElseThrow().copyTo(data);

        Profile profile = data.loadProfile();
        assertThat(profile.address()).isEqualTo(new PostalAddress("Max Mustermann", "", "Musterstraße 1", "10115", "Berlin", "DE"));
        assertThat(profile.taxNumber()).isEqualTo("12/345/67890");
        assertThat(profile.bic()).isEqualTo("COBADEFFXXX");
        assertThat(profile.paymentTermDays()).isEqualTo(30);
        assertThat(data.loadCustomers()).containsExactly(
                new Customer("AG", new PostalAddress("Anderswo AG", "Einkauf", "Weg 3", "50667", "Köln", "DE"), ""),
                new Customer("BG", new PostalAddress("Beispiel GmbH", "", "Beispielweg 2", "20095", "Hamburg", "DE"), ""));
        assertThat(data.loadCounters()).isEqualTo(Map.of("25 - BG - {NNN}", 12, "26 - BG - {NNN}", 5));
        Draft draft = data.loadDraft().orElseThrow();
        assertThat(draft.customerCode()).isEqualTo("BG");
        assertThat(draft.periodStart()).isEqualTo(LocalDate.of(2026, Month.JANUARY, 1));
        assertThat(draft.items()).containsExactly(new Item("Entwicklung", "Test\nEinführung", new BigDecimal("8"), Unit.HOUR,
                new BigDecimal("75.5"), Taxation.STANDARD, new BigDecimal("19"), ""));
    }

    /** The most important point: no number is used twice after the change. */
    @Test
    void numberingContinues() throws IOException {
        LegacyImport.find(old).orElseThrow().copyTo(data);
        InvoiceService service = new InvoiceService(data);
        Draft draft = data.loadDraft().orElseThrow();

        assertThat(service.nextRunningNumber(draft)).isEqualTo(6);
        assertThat(service.invoice(draft, 6).number()).isEqualTo("26 - BG - 006");
        assertThat(service.invoice(draft, 6).problems()).isEmpty();
    }

    @Test
    void subfolderIsFoundAndCountersAndRequestAreOptional() throws IOException {
        Path base = Files.createDirectory(old.resolve("base"));
        Files.writeString(Files.createDirectory(base.resolve("data")).resolve("company.properties"), COMPANY);

        LegacyImport.find(base).orElseThrow().copyTo(data);

        assertThat(data.loadCustomers()).hasSize(2);
        assertThat(data.loadCounters()).isEmpty();
        assertThat(data.loadDraft()).isEmpty();
    }

    @Test
    void folderWithoutOldDataIsNotAccepted() {
        assertThat(LegacyImport.find(target)).isEmpty();
    }

    @Test
    void existingDataIsNotOverwritten() throws IOException {
        data.saveProfile(Samples.PROFILE);
        LegacyImport oldData = LegacyImport.find(old).orElseThrow();

        assertThatExceptionOfType(InputException.class).isThrownBy(() -> oldData.copyTo(data))
                .withMessage(Messages.get("error.importNotEmpty"));
        assertThat(data.loadProfile()).isEqualTo(Samples.PROFILE);
    }

    @Test
    void strangeAddressStopsTheImportBeforeAnythingIsWritten() throws IOException {
        write("company.properties", COMPANY.replace("|Beispielweg 2", ""));
        LegacyImport oldData = LegacyImport.find(old).orElseThrow();

        assertThatExceptionOfType(InputException.class).isThrownBy(() -> oldData.copyTo(data))
                .withMessageContaining("Beispiel GmbH, 20095 Hamburg");
        assertThat(data.isEmpty()).isTrue();
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(old.resolve(fileName), content);
    }
}
