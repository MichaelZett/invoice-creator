package de.zettsystems.invoicecreator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class UserInputTest {
    private final Locale original = Messages.locale();

    @AfterEach
    void restoreLocale() {
        Messages.setLocale(original);
    }

    @ParameterizedTest
    @CsvSource({"8, 8", "'7,5', 7.5", "7.5, 7.5", "'1.234,56', 1234.56", "'1234,5', 1234.5", "1.234.567, 1234567", "0.125, 0.125",
            "1234.5678, 1234.5678", "'0,125', 0.125", "-1, -1", "' 75 € ', 75", "'19 %', 19"})
    void numbersAreReadInBothNotations(String text, BigDecimal expected) {
        assertThat(UserInput.decimal(text, "label.quantity")).isEqualByComparingTo(expected);
    }

    /** 1.234 could be a thousand or a little more than one, so the user has to decide. */
    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1.234", "-12.345", "1,234.56", "12.34,5", "1,", ",5", "1e3"})
    void unclearNumbersAreRefused(String text) {
        assertThatExceptionOfType(InputException.class).isThrownBy(() -> UserInput.decimal(text, "label.quantity"))
                .withMessage(Messages.get("error.number", Messages.get("label.quantity"), text));
    }

    @Test
    void runningNumbersArePositive() {
        assertThat(UserInput.positive(" 12 ", "label.runningNumber")).isEqualTo(12);
        for (String text : new String[]{"0", "-1", "1.5", "", "9999999999"}) {
            assertThatExceptionOfType(InputException.class).isThrownBy(() -> UserInput.positive(text, "label.runningNumber"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"3.2.2026", "03.02.2026", "2026-02-03", " 2026-2-3 "})
    void datesAreReadInBothNotations(String text) {
        assertThat(UserInput.date(text, "label.issueDate")).isEqualTo(LocalDate.of(2026, Month.FEBRUARY, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "31.02.2026", "3.2.26", "02/03/2026"})
    void impossibleDatesAreRefused(String text) {
        assertThatExceptionOfType(InputException.class).isThrownBy(() -> UserInput.date(text, "label.issueDate"))
                .withMessage(Messages.get("error.date", Messages.get("label.issueDate"), text));
    }

    @Test
    void valuesAreShownInTheChosenLanguageAndCanBeReadAgain() {
        BigDecimal number = new BigDecimal("1234.50");

        Messages.setLocale(Locale.GERMAN);
        assertThat(UserInput.show(number)).isEqualTo("1234,5");
        assertThat(UserInput.show(Samples.ISSUE_DATE)).isEqualTo("03.02.2026");
        assertThat(UserInput.showMoney(number)).isEqualTo("1.234,50 €");
        assertThat(UserInput.decimal(UserInput.show(new BigDecimal("1.234")), "label.quantity")).isEqualTo("1.234");

        Messages.setLocale(Locale.ENGLISH);
        assertThat(UserInput.show(number)).isEqualTo("1234.5");
        assertThat(UserInput.show(Samples.ISSUE_DATE)).isEqualTo("2026-02-03");
        assertThat(UserInput.showMoney(number)).isEqualTo("1,234.50 €");
    }
}
