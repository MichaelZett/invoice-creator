package de.zettsystems.invoicecreator;

import java.io.Serial;
import java.util.Objects;

/** Something the user can correct. The message is already in the user's language. */
final class InputException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    InputException(String key, Object... args) {
        super(Messages.get(key, args));
    }

    @Override
    public String getMessage() {
        return Objects.requireNonNull(super.getMessage());
    }
}
