package io.github.fherbreteau.matrix_client.test.coverage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.commons.support.AnnotationSupport;

import io.github.fherbreteau.matrix_client.test.coverage.EndpointInventory.Entry;
import io.github.fherbreteau.matrix_client.test.coverage.EndpointInventory.Status;
import io.github.fherbreteau.matrix_client.test.homeserver.HomeserverExtension;

class EndpointInventoryTest {

    private static final Path CORE_SOURCES = Path.of("../matrix-core/src/main/java");
    private static final Pattern ENDPOINT_ANCHOR = Pattern
            .compile("@spec\\s+https://spec\\.matrix\\.org/v[0-9.]+/client-server-api/"
                    + "#((?:get|put|post|delete|patch)(?:_matrix|well|\\.well)[A-Za-z0-9_.-]*)");

    private final EndpointInventory inventory = EndpointInventory.load();

    @Test
    void listsEveryEndpointWhichTheSdkReferences() throws IOException {
        Map<String, Entry> entries = inventory.entries().stream()
                .collect(Collectors.toMap(Entry::anchor, Function.identity()));
        List<String> anchors;
        try (Stream<Path> files = Files.walk(CORE_SOURCES)) {
            anchors = files.filter(file -> file.toString().endsWith(".java"))
                    .flatMap(file -> ENDPOINT_ANCHOR.matcher(read(file)).results().map(result -> result.group(1)))
                    .distinct().toList();
        }

        assertThat(anchors).isNotEmpty();
        assertThat(anchors).filteredOn(
                anchor -> !entries.containsKey(anchor) || entries.get(anchor).status() == Status.NOT_IMPLEMENTED)
                .as("endpoints of the SDK which the inventory does not list as implemented").isEmpty();
    }

    @Test
    void namesTestClassesWhichVerifyTheirRequests() {
        assertThat(inventory.entries()).filteredOn(entry -> entry.status() == Status.TESTED).allSatisfy(
                entry -> assertThat(AnnotationSupport.findRepeatableAnnotations(testClass(entry), ExtendWith.class)
                        .stream().flatMap(extensions -> Stream.of(extensions.value())))
                        .as(entry + " is declared as tested by " + entry.detail()).contains(HomeserverExtension.class));
    }

    @Test
    void rejectsAnEntryWithoutDetailOrWithAnUnknownStatus() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> EndpointInventory.parse(List.of("GET /_matrix/client/versions pending")))
                .withMessageContaining("/_matrix/client/versions");
        assertThatIllegalArgumentException().isThrownBy(() -> EndpointInventory.parse(List.of("GET /a done SomeTest")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> EndpointInventory.parse(List.of("GET /a pending why", "GET /a pending why")));
    }

    @Test
    void matchesARequestToTheMostLiteralTemplate() {
        EndpointInventory paths = EndpointInventory
                .parse(List.of("GET /v3/rooms/{roomId}/{other} pending x", "GET /v3/rooms/{roomId}/state pending x",
                        "GET /v3/rooms/{roomId}/state/{eventType}/{stateKey} pending x", "GET /v3/rules/ pending x"));

        assertThat(paths.find("GET", "/v3/rooms/%21a%3Alocalhost/state").map(Entry::path))
                .contains("/v3/rooms/{roomId}/state");
        assertThat(paths.find("GET", "/v3/rooms/a/state/m.room.name/").map(Entry::path))
                .contains("/v3/rooms/{roomId}/state/{eventType}/{stateKey}");
        assertThat(paths.find("GET", "/v3/rooms/a/state/m.room.name").map(Entry::path))
                .contains("/v3/rooms/{roomId}/state/{eventType}/{stateKey}");
        assertThat(paths.find("GET", "/v3/rules/")).isPresent();
        assertThat(paths.find("PUT", "/v3/rooms/a/state")).isEmpty();
    }

    private static Class<?> testClass(Entry entry) {
        String name = "io.github.fherbreteau.matrix_client.test." + entry.detail();
        try {
            return Class.forName(name, false, EndpointInventoryTest.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new AssertionError(entry + " is declared as tested by the missing class " + name, e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
