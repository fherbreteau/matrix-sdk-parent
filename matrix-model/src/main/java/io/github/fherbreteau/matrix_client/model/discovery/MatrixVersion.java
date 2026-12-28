package io.github.fherbreteau.matrix_client.model.discovery;

import static java.util.Objects.requireNonNull;

import java.util.Comparator;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A version of the Matrix specification, as advertised by a homeserver.
 * <p>
 * Global versions have the form {@code vX.Y} and exist since v1.1. Before that, each API had its own historical
 * {@code rX.Y.Z} versions, which {@code /versions} may still return. Every historical version is older than every
 * global version.
 *
 * @param major      major number
 * @param minor      minor number
 * @param patch      patch number, always {@code 0} for a global version
 * @param historical {@code true} for an {@code rX.Y.Z} version
 * @spec https://spec.matrix.org/v1.19/#specification-versions Specification Versions
 */
public record MatrixVersion(int major, int minor, int patch, boolean historical) implements Comparable<MatrixVersion> {

    private static final Pattern GLOBAL_PATTERN = Pattern.compile("v(\\d{1,9})\\.(\\d{1,9})");

    private static final Pattern HISTORICAL_PATTERN = Pattern.compile("r(\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9})");

    private static final Comparator<MatrixVersion> ORDER = Comparator
            .<MatrixVersion, Boolean>comparing(version -> !version.historical()).thenComparingInt(MatrixVersion::major)
            .thenComparingInt(MatrixVersion::minor).thenComparingInt(MatrixVersion::patch);

    /** Minimum specification version a homeserver must advertise to be supported by the SDK. */
    public static final MatrixVersion MINIMUM_SUPPORTED = of(1, 10);

    /**
     * Creates a specification version.
     *
     * @param major      major number
     * @param minor      minor number
     * @param patch      patch number
     * @param historical {@code true} for an {@code rX.Y.Z} version
     * @throws IllegalArgumentException if a number is negative, or a global version has a patch number
     */
    public MatrixVersion {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("Version numbers must not be negative");
        }
        if (!historical && patch != 0) {
            throw new IllegalArgumentException("A global version has no patch number");
        }
    }

    /**
     * Creates the global version {@code v<major>.<minor>}.
     *
     * @param major major number
     * @param minor minor number
     * @return the version
     * @throws IllegalArgumentException if a number is negative
     */
    public static MatrixVersion of(int major, int minor) {
        return new MatrixVersion(major, minor, 0, false);
    }

    /**
     * Parses a {@code vX.Y} or {@code rX.Y.Z} version.
     *
     * @param value text to parse
     * @return the version, or empty when the text has neither form
     * @throws NullPointerException if {@code value} is {@code null}
     */
    public static Optional<MatrixVersion> parse(String value) {
        requireNonNull(value);
        Matcher global = GLOBAL_PATTERN.matcher(value);
        if (global.matches()) {
            return Optional.of(of(Integer.parseInt(global.group(1)), Integer.parseInt(global.group(2))));
        }
        Matcher old = HISTORICAL_PATTERN.matcher(value);
        if (old.matches()) {
            return Optional.of(new MatrixVersion(Integer.parseInt(old.group(1)), Integer.parseInt(old.group(2)),
                    Integer.parseInt(old.group(3)), true));
        }
        return Optional.empty();
    }

    @Override
    public int compareTo(MatrixVersion other) {
        return ORDER.compare(this, other);
    }

    /**
     * Returns the version in the form used by the specification.
     *
     * @return {@code vX.Y}, or {@code rX.Y.Z} for a historical version
     */
    @Override
    public String toString() {
        return historical ? "r" + major + "." + minor + "." + patch : "v" + major + "." + minor;
    }
}
