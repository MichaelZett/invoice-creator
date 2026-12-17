package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.LineItem;
import de.zettsystems.einvoice.Unit;

import java.io.Serializable;
import java.math.BigDecimal;

/** One item as entered by the user. */
record Item(String name, String description, BigDecimal quantity, Unit unit, BigDecimal unitPrice,
            Taxation taxation, BigDecimal vatPercent, String exemptionReason) implements Serializable {

    LineItem toLineItem() {
        return new LineItem(name, description, quantity, unit, unitPrice, taxation.vat(vatPercent, exemptionReason));
    }
}
