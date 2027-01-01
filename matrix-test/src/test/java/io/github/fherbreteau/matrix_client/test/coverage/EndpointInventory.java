package io.github.fherbreteau.matrix_client.test.coverage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** The endpoints of the specification and how each of them is covered. */
public record EndpointInventory(List<Entry> entries) {

    private static final String RESOURCE = "/coverage/endpoints.txt";

    /** How an endpoint is covered. */
    public enum Status {
        TESTED, PENDING, NOT_TESTABLE, NOT_IMPLEMENTED, KNOWN_FAILURE
    }

    /** One endpoint; the detail is the covering test class or the reason why there is none. */
    public record Entry(String method, String path, Status status, String detail) {

        /** The anchor of the endpoint in the specification, as used by the {@code @spec} tags. */
        public String anchor() {
            return method.toLowerCase(Locale.ROOT) + path.replaceAll("[/{}.]", "").toLowerCase(Locale.ROOT);
        }

        // Number of literal segments when the path matches, or -1.
        private int match(String[] requested) {
            String[] template = path.split("/", -1);
            // The state key of a state event may be empty, and is then omitted with its slash.
            boolean omitted = requested.length == template.length - 1 && path.endsWith("/{stateKey}");
            if (requested.length != template.length && !omitted) {
                return -1;
            }
            int literals = 0;
            for (int index = 0; index < requested.length; index++) {
                if (!template[index].startsWith("{")) {
                    if (!template[index].equals(requested[index])) {
                        return -1;
                    }
                    literals++;
                }
            }
            return literals;
        }

        @Override
        public String toString() {
            return method + " " + path;
        }
    }

    public EndpointInventory {
        entries = List.copyOf(entries);
    }

    /** Reads the inventory of the project. */
    public static EndpointInventory load() {
        InputStream resource = Objects.requireNonNull(EndpointInventory.class.getResourceAsStream(RESOURCE), RESOURCE);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            return parse(reader.lines().toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Parses inventory lines; blank lines and lines starting with {@code #} are ignored. */
    public static EndpointInventory parse(List<String> lines) {
        List<Entry> entries = new ArrayList<>();
        Set<String> endpoints = new HashSet<>();
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.strip().split("\\s+", 4);
            if (fields.length < 4) {
                throw new IllegalArgumentException("Entry without status or detail: " + line);
            }
            Status status = Arrays.stream(Status.values())
                    .filter(value -> value.name().toLowerCase(Locale.ROOT).replace('_', '-').equals(fields[2]))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown status: " + line));
            if (!endpoints.add(fields[0] + " " + fields[1])) {
                throw new IllegalArgumentException("Duplicate entry: " + line);
            }
            entries.add(new Entry(fields[0], fields[1], status, fields[3]));
        }
        return new EndpointInventory(entries);
    }

    /** The entry of a request, preferring the template with the most literal segments. */
    public Optional<Entry> find(String method, String rawPath) {
        String[] requested = rawPath.split("/", -1);
        return entries.stream().filter(entry -> entry.method().equals(method) && entry.match(requested) >= 0)
                .max(Comparator.comparingInt(entry -> entry.match(requested)));
    }

    /** The endpoints which a test class must send. */
    public List<Entry> testedBy(String testClass) {
        return entries.stream().filter(entry -> entry.status() == Status.TESTED && entry.detail().equals(testClass))
                .toList();
    }
}
