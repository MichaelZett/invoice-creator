package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Vat;

import java.math.BigDecimal;

/** The choices for an item's VAT. */
enum Taxation {
    STANDARD {
        @Override
        Vat vat(BigDecimal percent, String reason) {
            return Vat.percent(percent);
        }
    },
    SMALL_BUSINESS {
        @Override
        Vat vat(BigDecimal percent, String reason) {
            return Vat.smallBusiness();
        }
    },
    REVERSE_CHARGE {
        @Override
        Vat vat(BigDecimal percent, String reason) {
            return Vat.reverseCharge();
        }
    },
    EXEMPT {
        @Override
        Vat vat(BigDecimal percent, String reason) {
            return Vat.exempt(reason);
        }
    };

    /** Rate and reason only matter where they apply. */
    abstract Vat vat(BigDecimal percent, String reason);
}
