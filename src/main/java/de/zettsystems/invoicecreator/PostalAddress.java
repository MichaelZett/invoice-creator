package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.Address;

/** Address as stored in the data folder. */
record PostalAddress(String name, String additionalLine, String street, String postalCode, String city, String country) {
    static final PostalAddress EMPTY = new PostalAddress("", "", "", "", "", "DE");

    Address toAddress() {
        return new Address(name, additionalLine, street, postalCode, city, country);
    }
}
