package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Takes over the data of the predecessor of this program, which kept {@code *.properties} files. Only reads them.
 */
final class LegacyImport {
    private static final String NUMBER_PATTERN = "{YY} - {CODE} - {NNN}";
    private static final int PAYMENT_TERM_DAYS = 30;
    private static final int MAX_ADDRESS_LINES = 4;
    private static final int MIN_ADDRESS_LINES = 3;
    private static final int PERCENT_SHIFT = 2;
    private static final Pattern COUNTER = Pattern.compile("(\\d{4})\\.([^.]+)");

    private final Path source;

    private LegacyImport(Path source) {
        this.source = source;
    }

    /** Finds the old data in the folder itself or in its subfolder {@code data}. */
    static Optional<LegacyImport> find(Path folder) {
        return List.of(folder, folder.resolve("data")).stream()
                .filter(candidate -> Files.isRegularFile(candidate.resolve("company.properties")))
                .findFirst().map(LegacyImport::new);
    }

    /** Fills a new data folder; one that already holds data stays as it is. */
    void copyTo(DataFolder target) throws IOException {
        if (!target.isEmpty()) {
            throw new InputException("error.importNotEmpty");
        }
        Properties company = load("company.properties");
        Profile profile = new Profile(
                new PostalAddress(value(company, "company.name"), "", value(company, "company.street"),
                        value(company, "company.postalCode"), value(company, "company.city"), "DE"),
                value(company, "company.taxNumber"), "", value(company, "bank.iban"), value(company, "bank.bic"),
                NUMBER_PATTERN, PAYMENT_TERM_DAYS, Taxation.STANDARD);
        Map<String, Customer> customers = new TreeMap<>();
        for (String key : split(value(company, "recipient.keys"), ",")) {
            customers.put(key, new Customer(value(company, "recipient." + key + ".shortCode"),
                    address(split(value(company, "recipient." + key + ".lines"), "|")), ""));
        }
        Map<String, Integer> counters = counters();
        Optional<Draft> draft = draft(customers);

        target.saveProfile(profile);
        target.saveCustomers(List.copyOf(customers.values()));
        target.saveCounters(counters);
        if (draft.isPresent()) {
            target.saveDraft(draft.get());
        }
    }

    private Map<String, Integer> counters() throws IOException {
        Map<String, Integer> counters = new TreeMap<>();
        Properties old = load("invoice-counters.properties");
        for (String key : old.stringPropertyNames()) {
            Matcher matcher = COUNTER.matcher(key);
            if (matcher.matches()) {
                LocalDate year = LocalDate.of(Integer.parseInt(matcher.group(1)), 1, 1);
                counters.put(new NumberPattern(NUMBER_PATTERN).series(year, matcher.group(2)), Integer.parseInt(value(old, key)));
            }
        }
        return counters;
    }

    private Optional<Draft> draft(Map<String, Customer> customers) throws IOException {
        Properties old = load("invoice-request.properties");
        Customer customer = customers.get(value(old, "recipientKey"));
        List<String> services = split(value(old, "serviceLines"), "|");
        if (customer == null || services.isEmpty()) {
            return Optional.empty();
        }
        Item item = new Item(services.getFirst(), String.join("\n", services.subList(1, services.size())),
                new BigDecimal(value(old, "hours")), Unit.HOUR, new BigDecimal(value(old, "hourlyRate")),
                Taxation.STANDARD, new BigDecimal(value(old, "vatRate")).movePointRight(PERCENT_SHIFT), "");
        LocalDate end = LocalDate.parse(value(old, "periodEnd"));
        return Optional.of(new Draft(customer.code(), end, LocalDate.parse(value(old, "periodStart")), end, List.of(item), ""));
    }

    /** Old addresses are name, optional second line, street and postal code with city. */
    private static PostalAddress address(List<String> lines) {
        if (lines.size() < MIN_ADDRESS_LINES || lines.size() > MAX_ADDRESS_LINES) {
            throw new InputException("error.importAddress", String.join(", ", lines));
        }
        String[] city = lines.getLast().split(" ", 2);
        return new PostalAddress(lines.getFirst(), lines.size() == MAX_ADDRESS_LINES ? lines.get(1) : "",
                lines.get(lines.size() - 2), city.length == 2 ? city[0] : "", city[city.length - 1].trim(), "DE");
    }

    private Properties load(String fileName) throws IOException {
        Properties properties = new Properties();
        Path file = source.resolve(fileName);
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                properties.load(in);
            }
        }
        return properties;
    }

    private static String value(Properties properties, String key) {
        return properties.getProperty(key, "").trim();
    }

    private static List<String> split(String value, String separator) {
        List<String> parts = new ArrayList<>(List.of(value.split(Pattern.quote(separator))));
        parts.replaceAll(String::trim);
        parts.removeIf(String::isEmpty);
        return parts;
    }
}
