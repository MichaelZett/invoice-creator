package de.zettsystems.invoicecreator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Reads numbers and dates the way people type them and shows them the same way. */
final class UserInput {
    private static final DateTimeFormatter GERMAN_DATE = strict("d.M.uuuu");
    private static final DateTimeFormatter ISO_DATE = strict("uuuu-M-d");
    private static final DateTimeFormatter GERMAN_OUTPUT = strict("dd.MM.uuuu");
    private static final DateTimeFormatter ISO_OUTPUT = strict("uuuu-MM-dd");
    private static final Pattern GERMAN_DECIMAL = Pattern.compile("-?(\\d+|\\d{1,3}(\\.\\d{3})+),\\d+");
    private static final Pattern GERMAN_THOUSANDS = Pattern.compile("-?\\d{1,3}(\\.\\d{3}){2,}");
    private static final Pattern PLAIN_NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    private UserInput() {
    }

    /** A single point followed by three digits could mean both notations, so it is refused instead of guessed. */
    static BigDecimal decimal(String text, String labelKey) {
        String value = text.replaceAll("[\\s\\p{Z}€%]+", "");
        if (GERMAN_DECIMAL.matcher(value).matches() || GERMAN_THOUSANDS.matcher(value).matches()) {
            return new BigDecimal(value.replace(".", "").replace(',', '.'));
        }
        if (PLAIN_NUMBER.matcher(value).matches() && !value.matches("-?[1-9]\\d{0,2}\\.\\d{3}")) {
            return new BigDecimal(value);
        }
        throw new InputException("error.number", Messages.get(labelKey), text.trim());
    }

    static int positive(String text, String labelKey) {
        if (!text.trim().matches("[1-9]\\d{0,8}")) {
            throw new InputException("error.number", Messages.get(labelKey), text.trim());
        }
        return Integer.parseInt(text.trim());
    }

    static LocalDate date(String text, String labelKey) {
        for (DateTimeFormatter format : List.of(GERMAN_DATE, ISO_DATE)) {
            try {
                return LocalDate.parse(text.trim(), format);
            } catch (DateTimeParseException _) {
                // try the next one
            }
        }
        throw new InputException("error.date", Messages.get(labelKey), text.trim());
    }

    static String show(LocalDate date) {
        return (isGerman() ? GERMAN_OUTPUT : ISO_OUTPUT).format(date);
    }

    static String show(BigDecimal value) {
        String plain = value.stripTrailingZeros().toPlainString();
        return isGerman() ? plain.replace('.', ',') : plain;
    }

    static String showMoney(BigDecimal amount) {
        return String.format(Messages.locale(), "%,.2f €", amount);
    }

    private static boolean isGerman() {
        return Locale.GERMAN.equals(Messages.locale());
    }

    private static DateTimeFormatter strict(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    }
}
