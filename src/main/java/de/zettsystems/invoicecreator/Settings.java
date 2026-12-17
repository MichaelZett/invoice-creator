package de.zettsystems.invoicecreator;

import java.nio.file.Path;
import java.util.Locale;
import java.util.prefs.Preferences;

/** What the program remembers outside the data folder: where that folder is and the language. */
final class Settings {
    private static final String FOLDER = "folder";
    private static final String LANGUAGE = "language";

    private final Preferences preferences;

    Settings(Preferences preferences) {
        this.preferences = preferences;
    }

    static Settings ofUser() {
        return new Settings(Preferences.userNodeForPackage(Settings.class));
    }

    Path folder() {
        return Path.of(preferences.get(FOLDER, Path.of(System.getProperty("user.home"), "Invoice-Creator").toString()));
    }

    void setFolder(Path folder) {
        preferences.put(FOLDER, folder.toAbsolutePath().toString());
    }

    Locale language() {
        return Locale.forLanguageTag(preferences.get(LANGUAGE, Messages.fromSystem(Locale.getDefault()).getLanguage()));
    }

    void setLanguage(Locale language) {
        preferences.put(LANGUAGE, language.getLanguage());
    }
}
