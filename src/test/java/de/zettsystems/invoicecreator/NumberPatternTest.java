package de.zettsystems.invoicecreator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class NumberPatternTest {

    @ParameterizedTest
    @CsvSource({
            "{YYYY}-{NNN}, 2026-{NNN}, 2026-007",
            "'{YY} - {CODE} - {NNN}', '26 - BG - {NNN}', '26 - BG - 007'",
            "{N}/{YYYY}, {N}/2026, 7/2026",
            "RE{NNNN}, RE{NNNN}, RE0007"})
    void numberAndSeriesFollowThePattern(String pattern, String series, String number) {
        NumberPattern numberPattern = new NumberPattern(pattern);

        assertThat(numberPattern.series(Samples.ISSUE_DATE, "BG")).isEqualTo(series);
        assertThat(numberPattern.number(Samples.ISSUE_DATE, "BG", 7)).isEqualTo(number);
    }

    @Test
    void longNumbersAreNotCut() {
        assertThat(new NumberPattern("{NN}").number(Samples.ISSUE_DATE, "BG", 1234)).isEqualTo("1234");
    }

    @Test
    void customerCodeNeverCountsAsPlaceholder() {
        assertThat(new NumberPattern("{CODE}-{NNN}").number(Samples.ISSUE_DATE, "{N}", 7)).isEqualTo("{N}-007");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{YYYY}", "{NNN}-{N}", "NNN"})
    void patternNeedsExactlyOneRunningNumber(String pattern) {
        assertThatExceptionOfType(InputException.class).isThrownBy(() -> new NumberPattern(pattern))
                .withMessage(Messages.get("error.numberPattern"));
    }
}
