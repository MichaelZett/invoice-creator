# Invoice-Creator

[![Build](https://github.com/MichaelZett/invoice-creator/actions/workflows/build.yml/badge.svg)](https://github.com/MichaelZett/invoice-creator/actions/workflows/build.yml)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=MichaelZett_invoice-creator&metric=alert_status)](https://sonarcloud.io/project/overview?id=MichaelZett_invoice-creator)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=MichaelZett_invoice-creator&metric=coverage)](https://sonarcloud.io/component_measures?id=MichaelZett_invoice-creator&metric=coverage)
[![Release](https://img.shields.io/github/v/release/MichaelZett/invoice-creator)](https://github.com/MichaelZett/invoice-creator/releases/latest)

Desktop program for freelancers and small businesses in Germany. It creates invoices as PDF that are also valid
e-invoices (E-Rechnung): ZUGFeRD / Factur-X with embedded XML in the profile EN 16931. Works offline, needs no account.

- Customers, your own data and items are edited in the program, in German or English. The invoice itself is German.
- Several items in hours, days, months, pieces, lump sums or kilometres
- VAT per item, small businesses (§ 19 UStG), reverse charge (§ 13b UStG) and other exemptions
- Consecutive invoice numbers following your own pattern
- A GiroCode on every invoice, so customers can pay with their banking app
- Every invoice is validated against PDF/A-3 and EN 16931 before it is stored

## Download

[Releases](../../releases) offer one ZIP per operating system (Windows, macOS, Linux) with a self-contained program. Java
does not need to be installed. Unzip and start `Invoice-Creator` (`Invoice-Creator.exe` on Windows).

The packages are not code-signed, so Windows SmartScreen or macOS Gatekeeper may warn on the first start. On Windows
choose *More info* → *Run anyway*. To be sure a download is genuine, see *Verifying downloads*.

## First steps

1. *My data*: enter name, address, tax number or VAT ID and bank account, then *Save*.
2. *Customers*: add a customer. The short code identifies the customer and can be part of invoice numbers.
3. *Invoice*: choose the customer, add items, look at the *Preview*, then *Create invoice*.

The preview uses no number. A created invoice does, and the program never overwrites or deletes one. The next invoice
starts with the items of the last one.

## Invoice numbers

The pattern is set under *My data*:

| Placeholder | Meaning |
|---|---|
| `{YYYY}`, `{YY}` | year of the invoice date |
| `{CODE}` | short code of the customer |
| `{NNN}` | running number, padded with zeros to as many digits as there are N |

`{YYYY}-{NNN}` gives `2026-001`, `2026-002` and starts again every year. With `{CODE}` every customer has their own count.

## Your data

Everything is stored in the data folder, by default `Invoice-Creator` in your home directory. *Data folder …* chooses
another one, for example in a folder that is backed up. It contains plain JSON files and the invoices under `invoices/`.

**Back this folder up.** Invoices have to be kept for years, and `counters.json` makes sure that no number is used twice.
Do not work on the same data folder from two computers at the same time.

*Import old data …* takes over the files of the predecessor of this program (`company.properties` and others) into an
empty data folder. The old files are only read.

## What it does not do

Credit notes, dunning, bookkeeping, sending invoices, and XRechnung for public authorities. The program checks the format
of an invoice. Whether the chosen VAT is right is up to you or your tax adviser.

## Verifying downloads

Every release contains `SHA256SUMS` with the checksums of the ZIP files and `SHA256SUMS.asc`, a GPG signature over that
file made with the key `037B 45BA 4CDD ACE9 8BEA  FEDC B44D DFE4 D21B 7E6C`.

```powershell
gpg --keyserver hkps://keys.openpgp.org --recv-keys 037B45BA4CDDACE98BEAFEDCB44DDFE4D21B7E6C
gpg --verify SHA256SUMS.asc SHA256SUMS
(Get-FileHash invoice-creator-windows.zip -Algorithm SHA256).Hash.ToLower()
```

The printed hash must equal the line for your ZIP in `SHA256SUMS`.

## Build

Java 25 is required. `./gradlew run` starts the program, `./gradlew build` runs the tests and checks, and
`./gradlew appImage` creates the package for your operating system under `build/app-image/`.

The invoices are made by the library [einvoice](https://github.com/MichaelZett/einvoice).

## Feedback

Found a bug or missing something? Open an [issue](../../issues/new/choose), but never attach a real invoice. Please read
[CONTRIBUTING.md](CONTRIBUTING.md) before a pull request. Security flaws go through [SECURITY.md](SECURITY.md).

## License

[Apache-2.0](LICENSE). The program collects and transmits no data, see [PRIVACY.md](PRIVACY.md).
