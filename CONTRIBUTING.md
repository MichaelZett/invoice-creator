# Contributing

Thanks for looking. The most valuable contribution is a precise bug report, the second most valuable a small, focused pull
request. Please open an issue first for anything beyond an obvious fix. Security flaws go through [SECURITY.md](SECURITY.md).

## What this tool will not do

- **No network.** No update check, no telemetry, no sending of invoices, as [PRIVACY.md](PRIVACY.md) promises.
- **No change to finished invoices.** They are never overwritten or deleted, and no number is used twice.
- **No real data in the repository.** Tests and examples use invented names, accounts and tax numbers.

## House rules

- You need Java 25. `./gradlew build` runs tests, ErrorProne, NullAway, SpotBugs and the coverage limits.
- Tests come with the change. Windows cannot be tested without a screen, so keep logic out of them.
- What belongs on the invoice or into its XML belongs into the library [einvoice](https://github.com/MichaelZett/einvoice).
- Every text goes through `Messages` and exists in German and English.
- Code, comments and documentation are in English. Visible changes get an entry in `CHANGELOG.md` under `## Unreleased`.

Releases and version numbers are handled by the maintainer.
