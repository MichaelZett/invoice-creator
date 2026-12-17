package de.zettsystems.invoicecreator;

import java.time.LocalDate;
import java.util.List;

/** What the user entered for the invoice; the last one is offered again as a template for the next. */
record Draft(String customerCode, LocalDate issueDate, LocalDate periodStart, LocalDate periodEnd,
             List<Item> items, String notes) {
    Draft {
        items = List.copyOf(items);
    }
}
