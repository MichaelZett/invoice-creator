package de.zettsystems.invoicecreator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Turns the texts of the forms into data. Kept apart from the windows so that it can be tested. */
final class Forms {
    private Forms() {
    }

    static Draft draft(Optional<Customer> customer, String issueDate, String periodStart, String periodEnd,
                       List<Item> items, String notes) {
        String code = customer.map(Customer::code).orElseThrow(() -> new InputException("error.customerMissing"));
        return new Draft(code, UserInput.date(issueDate, "label.issueDate"), UserInput.date(periodStart, "label.periodStart"),
                UserInput.date(periodEnd, "label.periodEnd"), items, notes.strip());
    }

    /**
     * Adds a customer or replaces the one that was edited.
     *
     * @param editedCode code of the edited customer before the change, empty for a new one
     */
    static List<Customer> withCustomer(List<Customer> customers, Optional<String> editedCode, Customer customer) {
        if (customer.code().isEmpty()) {
            throw new InputException("error.codeMissing");
        }
        if (customer.address().name().isBlank()) {
            throw new InputException("error.nameMissing");
        }
        List<Customer> changed = new ArrayList<>(customers);
        editedCode.ifPresent(code -> changed.removeIf(other -> other.code().equals(code)));
        if (changed.stream().anyMatch(other -> other.code().equalsIgnoreCase(customer.code()))) {
            throw new InputException("error.codeUsed", customer.code());
        }
        changed.add(customer);
        changed.sort(Comparator.comparing(other -> other.address().name(), String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(changed);
    }
}
