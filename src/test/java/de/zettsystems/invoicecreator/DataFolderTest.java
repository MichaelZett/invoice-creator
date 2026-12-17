package de.zettsystems.invoicecreator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIOException;

class DataFolderTest {
    @TempDir
    private Path folder;

    @Test
    void everythingIsReadBackAsItWasSaved() throws IOException {
        DataFolder data = new DataFolder(folder.resolve("new"));
        Draft draft = Samples.draft("BG", Samples.ITEM);
        List<Customer> customers = List.of(Samples.CUSTOMER, Samples.AUSTRIAN);

        data.saveProfile(Samples.PROFILE);
        data.saveCustomers(customers);
        data.saveDraft(draft);
        data.saveCounters(Map.of("2026-{NNN}", 5));

        DataFolder again = new DataFolder(folder.resolve("new"));
        assertThat(again.loadProfile()).isEqualTo(Samples.PROFILE);
        assertThat(again.loadCustomers()).isEqualTo(customers);
        assertThat(again.loadDraft()).contains(draft);
        assertThat(again.loadCounters()).isEqualTo(Map.of("2026-{NNN}", 5));
        assertThat(folder.resolve("new")).isDirectoryNotContaining("glob:**.tmp");
        assertThat(again.isEmpty()).isFalse();
    }

    @Test
    void newFolderStartsEmpty() throws IOException {
        DataFolder data = new DataFolder(folder);

        assertThat(data.isEmpty()).isTrue();
        assertThat(data.loadProfile()).isEqualTo(Profile.EMPTY);
        assertThat(data.loadCustomers()).isEmpty();
        assertThat(data.loadDraft()).isEmpty();
        assertThat(data.loadCounters()).isEmpty();
    }

    @Test
    void invoicesAreNeverOverwritten() throws IOException {
        DataFolder data = new DataFolder(folder);
        Path file = data.saveInvoice("a.pdf", new byte[]{1});

        byte[] other = {2};
        assertThatExceptionOfType(FileAlreadyExistsException.class).isThrownBy(() -> data.saveInvoice("a.pdf", other));
        assertThat(file).hasBinaryContent(new byte[]{1});
    }

    @Test
    void previewIsReplaced() throws IOException {
        DataFolder data = new DataFolder(folder);
        data.savePreview(new byte[]{1, 2});

        assertThat(data.savePreview(new byte[]{3})).hasBinaryContent(new byte[]{3});
    }

    @Test
    void incompleteFileIsReportedInsteadOfGuessed() throws IOException {
        Files.writeString(folder.resolve("profile.json"), "{\"taxNumber\": \"1\"}");

        assertThatIOException().isThrownBy(() -> new DataFolder(folder).loadProfile());
    }
}
