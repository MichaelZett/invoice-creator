package de.zettsystems.invoicecreator;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.io.IOException;
import java.io.Serial;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/** The folder with the user's data as JSON files and the finished invoices. */
final class DataFolder {
    private static final String PROFILE = "profile.json";
    private static final String CUSTOMERS = "customers.json";
    private static final String COUNTERS = "counters.json";
    private static final String DRAFT = "draft.json";
    private static final String INVOICES = "invoices";
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES, DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .addModule(new SimpleModule()
                    .addSerializer(LocalDate.class, ToStringSerializer.instance)
                    .addDeserializer(LocalDate.class, new IsoDate()))
            .build();

    private final Path folder;

    DataFolder(Path folder) {
        this.folder = folder;
    }

    Path path() {
        return folder;
    }

    Profile loadProfile() throws IOException {
        return load(PROFILE, new TypeReference<Profile>() { }).orElse(Profile.EMPTY);
    }

    void saveProfile(Profile profile) throws IOException {
        save(PROFILE, profile);
    }

    List<Customer> loadCustomers() throws IOException {
        return load(CUSTOMERS, new TypeReference<List<Customer>>() { }).orElse(List.of());
    }

    void saveCustomers(List<Customer> customers) throws IOException {
        save(CUSTOMERS, customers);
    }

    Optional<Draft> loadDraft() throws IOException {
        return load(DRAFT, new TypeReference<>() { });
    }

    void saveDraft(Draft draft) throws IOException {
        save(DRAFT, draft);
    }

    /** Last running number per series. */
    Map<String, Integer> loadCounters() throws IOException {
        return new TreeMap<>(load(COUNTERS, new TypeReference<Map<String, Integer>>() { }).orElse(Map.of()));
    }

    void saveCounters(Map<String, Integer> counters) throws IOException {
        save(COUNTERS, counters);
    }

    boolean isEmpty() {
        return Stream.of(PROFILE, CUSTOMERS, COUNTERS).map(folder::resolve).noneMatch(Files::exists);
    }

    /** Stores a finished invoice and never overwrites one. */
    Path saveInvoice(String fileName, byte[] pdf) throws IOException {
        Path target = Files.createDirectories(folder.resolve(INVOICES)).resolve(fileName);
        return Files.write(target, pdf, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    Path savePreview(byte[] pdf) throws IOException {
        return Files.write(Files.createDirectories(folder).resolve("preview.pdf"), pdf);
    }

    private <T> Optional<T> load(String fileName, TypeReference<T> type) throws IOException {
        Path file = folder.resolve(fileName);
        return Files.exists(file) ? Optional.of(JSON.readValue(Files.readAllBytes(file), type)) : Optional.empty();
    }

    /** Replaces the file in one step, so that a crash never leaves half a file behind. */
    private void save(String fileName, Object value) throws IOException {
        Files.createDirectories(folder);
        Path complete = folder.resolve(fileName + ".tmp");
        Files.write(complete, JSON.writeValueAsBytes(value));
        Files.move(complete, folder.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
    }

    private static final class IsoDate extends StdScalarDeserializer<LocalDate> {
        @Serial
        private static final long serialVersionUID = 1L;

        IsoDate() {
            super(LocalDate.class);
        }

        @Override
        public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            return LocalDate.parse(parser.getText());
        }
    }
}
