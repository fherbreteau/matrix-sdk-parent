package io.github.fherbreteau.matrix_client.model.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class MatrixVersionTest {

    @Test
    void parsesGlobalAndHistoricalVersions() {
        assertThat(MatrixVersion.parse("v1.10")).contains(MatrixVersion.of(1, 10));
        assertThat(MatrixVersion.parse("r0.6.1")).contains(new MatrixVersion(0, 6, 1, true));
        assertThat(MatrixVersion.of(1, 10)).hasToString("v1.10");
        assertThat(new MatrixVersion(0, 6, 1, true)).hasToString("r0.6.1");
    }

    @Test
    void ignoresMalformedVersions() {
        assertThat(Stream.of("", "1.10", "v1", "v1.10.1", "r0.6", "v1.x", "v-1.0", "v1.99999999999"))
                .allSatisfy(value -> assertThat(MatrixVersion.parse(value)).isEmpty());
    }

    @Test
    void ordersNumericallyWithHistoricalVersionsFirst() {
        List<MatrixVersion> versions = Stream.of("v1.10", "v2.0", "r0.6.1", "v1.9", "r9.0.0")
                .map(value -> MatrixVersion.parse(value).orElseThrow()).sorted().toList();

        assertThat(versions).map(MatrixVersion::toString).containsExactly("r0.6.1", "r9.0.0", "v1.9", "v1.10", "v2.0");
    }

    @Test
    void rejectsInvalidNumbers() {
        assertThatIllegalArgumentException().isThrownBy(() -> MatrixVersion.of(-1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new MatrixVersion(1, 10, 1, false));
    }

    @Test
    void findsTheMinimumAmongAdvertisedVersions() {
        MatrixVersion minimum = MatrixVersion.MINIMUM_SUPPORTED;

        assertThat(new VersionsResponse(null, List.of("r0.6.1", "v1.9", "v1.11")).supports(minimum)).isTrue();
        assertThat(new VersionsResponse(null, List.of("r9.0.0", "v1.9", "unknown")).supports(minimum)).isFalse();
        assertThat(new VersionsResponse(null, List.of()).supports(minimum)).isFalse();
    }
}
