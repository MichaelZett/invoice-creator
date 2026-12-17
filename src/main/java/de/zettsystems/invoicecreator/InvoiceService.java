package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.EInvoiceValidator;
import de.zettsystems.einvoice.Invoice;
import de.zettsystems.einvoice.InvoicePdf;
import de.zettsystems.einvoice.InvoiceProblem;
import de.zettsystems.einvoice.ServicePeriod;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Turns the user's input into a numbered invoice in the data folder. */
final class InvoiceService {
    private final DataFolder data;

    InvoiceService(DataFolder data) {
        this.data = data;
    }

    /** First unused running number in the series the invoice belongs to. */
    int nextRunningNumber(Draft draft) throws IOException {
        return lastRunningNumber(series(data.loadProfile(), draft)) + 1;
    }

    /** The complete invoice. Refuses used running numbers and incomplete data. */
    Invoice invoice(Draft draft, int runningNumber) throws IOException {
        Profile profile = data.loadProfile();
        Customer customer = customer(draft.customerCode());
        int last = lastRunningNumber(series(profile, draft));
        if (runningNumber <= last) {
            throw new InputException("error.numberUsed", last);
        }
        String number = new NumberPattern(profile.numberPattern()).number(draft.issueDate(), customer.code(), runningNumber);
        Invoice invoice = new Invoice(profile.toSeller(), customer.toBuyer(), number, draft.issueDate(),
                draft.issueDate().plusDays(profile.paymentTermDays()),
                new ServicePeriod(draft.periodStart(), draft.periodEnd()),
                draft.items().stream().map(Item::toLineItem).toList(),
                List.of(draft.notes()), "Rechnung " + number);
        requireComplete(invoice.problems());
        return invoice;
    }

    /** Writes the invoice to a file that the next preview replaces. Uses no number. */
    Path writePreview(Draft draft, int runningNumber) throws IOException {
        return data.savePreview(InvoicePdf.create(invoice(draft, runningNumber)));
    }

    /**
     * Creates the invoice, checks it and stores it. The running number counts as used only if that succeeds.
     *
     * @return the PDF file
     */
    Path issue(Draft draft, int runningNumber) throws IOException {
        Invoice invoice = invoice(draft, runningNumber);
        byte[] pdf = InvoicePdf.create(invoice);
        List<String> findings = EInvoiceValidator.findings(pdf);
        if (!findings.isEmpty()) {
            throw new IOException(Messages.get("error.validation", String.join("\n", findings)));
        }
        data.saveDraft(draft);
        return store(invoice, pdf, series(data.loadProfile(), draft), runningNumber);
    }

    /** Takes the number first: should the program stop in between, a number is missing, but never used twice. */
    private Path store(Invoice invoice, byte[] pdf, String series, int runningNumber) throws IOException {
        Map<String, Integer> before = data.loadCounters();
        Map<String, Integer> after = data.loadCounters();
        after.put(series, runningNumber);
        data.saveCounters(after);
        try {
            return data.saveInvoice(fileName(invoice), pdf);
        } catch (IOException e) {
            data.saveCounters(before);
            throw e;
        }
    }

    /** Invoice numbers may contain characters that are not allowed in file names. {@code 26 - AB - 006} becomes 26AB006. */
    static String fileName(Invoice invoice) {
        String number = invoice.number().replace(" - ", "").replaceAll("[^\\p{L}\\p{N}_-]+", "-");
        return invoice.issueDate() + "_Rechnung_" + number + ".pdf";
    }

    private static void requireComplete(Set<InvoiceProblem> problems) {
        if (!problems.isEmpty()) {
            throw new InputException("error.problems", problems.stream()
                    .map(problem -> "• " + Messages.get("problem." + problem.name())).collect(Collectors.joining("\n")));
        }
    }

    private String series(Profile profile, Draft draft) throws IOException {
        return new NumberPattern(profile.numberPattern()).series(draft.issueDate(), customer(draft.customerCode()).code());
    }

    private int lastRunningNumber(String series) throws IOException {
        return data.loadCounters().getOrDefault(series, 0);
    }

    private Customer customer(String code) throws IOException {
        return data.loadCustomers().stream().filter(customer -> customer.code().equals(code)).findFirst()
                .orElseThrow(() -> new InputException("error.customerMissing"));
    }
}
