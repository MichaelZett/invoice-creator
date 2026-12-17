package de.zettsystems.invoicecreator;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pattern for invoice numbers. {@code {YYYY}} and {@code {YY}} stand for the year, {@code {CODE}} for the customer and
 * {@code {N}} for the running number, padded with zeros to the count of N.
 *
 * <p>Everything but the running number forms the series: a pattern with the year starts at 1 every year, one with the
 * customer counts every customer separately.
 */
record NumberPattern(String text) {
    static final String DEFAULT = "{YYYY}-{NNN}";
    private static final Pattern RUNNING_NUMBER = Pattern.compile("\\{(N+)}");
    private static final int CENTURY = 100;

    NumberPattern {
        text = text.trim();
        if (RUNNING_NUMBER.matcher(text).results().count() != 1) {
            throw new InputException("error.numberPattern");
        }
    }

    /** Identifies the series of numbers, e.g. {@code 2026-{NNN}}. */
    String series(LocalDate issueDate, String customerCode) {
        return fill(text, issueDate, customerCode);
    }

    String number(LocalDate issueDate, String customerCode, int runningNumber) {
        Matcher placeholder = RUNNING_NUMBER.matcher(text);
        if (!placeholder.find()) {
            throw new IllegalStateException("No running number in " + text);
        }
        String digits = String.valueOf(runningNumber);
        String padded = "0".repeat(Math.max(0, placeholder.group(1).length() - digits.length())) + digits;
        // Filled separately, so that a customer code never counts as a placeholder.
        return fill(text.substring(0, placeholder.start()), issueDate, customerCode) + padded
                + fill(text.substring(placeholder.end()), issueDate, customerCode);
    }

    private static String fill(String part, LocalDate issueDate, String customerCode) {
        return part.replace("{YYYY}", String.format(Locale.ROOT, "%04d", issueDate.getYear()))
                .replace("{YY}", String.format(Locale.ROOT, "%02d", issueDate.getYear() % CENTURY))
                .replace("{CODE}", customerCode);
    }
}
