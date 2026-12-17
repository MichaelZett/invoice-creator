package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Buyer;

/**
 * A known customer.
 *
 * @param code short name that identifies the customer and can be part of invoice numbers
 */
record Customer(String code, PostalAddress address, String vatId) {
    static final Customer EMPTY = new Customer("", PostalAddress.EMPTY, "");

    Customer {
        code = code.trim();
    }

    Buyer toBuyer() {
        return new Buyer(address.toAddress(), vatId);
    }

    @Override
    public String toString() {
        return address.name() + " (" + code + ")";
    }
}
