package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Unit;

import java.math.BigDecimal;

/** An item the way it was typed in. */
record ItemInput(String name, String description, String quantity, Unit unit, String unitPrice,
                 Taxation taxation, String vatPercent, String exemptionReason) {

    /** Rate and reason only count if the taxation uses them. */
    Item toItem() {
        BigDecimal percent = taxation == Taxation.STANDARD ? UserInput.decimal(vatPercent, "label.vatPercent") : BigDecimal.ZERO;
        Item item = new Item(name.trim(), description.strip(), UserInput.decimal(quantity, "label.quantity"), unit,
                UserInput.decimal(unitPrice, "label.unitPrice"), taxation, percent,
                taxation == Taxation.EXEMPT ? exemptionReason.trim() : "");
        item.toLineItem().problems().stream().findFirst().ifPresent(problem -> {
            throw new InputException("problem." + problem.name());
        });
        return item;
    }
}
