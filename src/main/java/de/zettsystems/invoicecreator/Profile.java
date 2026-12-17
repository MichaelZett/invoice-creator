package de.zettsystems.invoicecreator;

import de.zettsystems.einvoice.BankAccount;
import de.zettsystems.einvoice.Seller;

/**
 * The user's own data and settings.
 *
 * @param numberPattern   pattern for invoice numbers, see {@link NumberPattern}
 * @param paymentTermDays days from the issue date to the due date
 * @param taxation        preset for new items
 */
record Profile(PostalAddress address, String taxNumber, String vatId, String iban, String bic,
               String numberPattern, int paymentTermDays, Taxation taxation) {
    private static final int DEFAULT_PAYMENT_TERM_DAYS = 14;
    static final Profile EMPTY = new Profile(PostalAddress.EMPTY, "", "", "", "",
            NumberPattern.DEFAULT, DEFAULT_PAYMENT_TERM_DAYS, Taxation.STANDARD);

    Profile {
        if (paymentTermDays < 0) {
            throw new InputException("error.paymentTerm");
        }
    }

    Seller toSeller() {
        return new Seller(address.toAddress(), taxNumber, vatId, new BankAccount(iban, bic));
    }
}
