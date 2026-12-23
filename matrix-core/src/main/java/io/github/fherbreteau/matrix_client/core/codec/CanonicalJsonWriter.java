package io.github.fherbreteau.matrix_client.core.codec;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;

/** Writes the dependency-free JSON value tree used by codec providers. */
public final class CanonicalJsonWriter {

    private static final BigInteger MAX_SAFE_INTEGER = BigInteger.valueOf(9_007_199_254_740_991L);
    private static final Comparator<String> CODE_POINT_ORDER = CanonicalJsonWriter::compareCodePoints;

    private CanonicalJsonWriter() {
    }

    /**
     * Writes a JSON tree using request rules, which allow finite fractional values.
     * 
     * @param value the JSON tree to write
     * @return the JSON string representation of the tree
     */
    public static String write(Object value) {
        return write(value, JsonSerializationMode.REQUEST);
    }

    /**
     * Writes a JSON tree using the requested value-validation rules.
     * 
     * @param value the JSON tree to write
     * @param mode  the serialization mode
     * @return the JSON string representation of the tree
     */
    public static String write(Object value, JsonSerializationMode mode) {
        StringBuilder output = new StringBuilder();
        append(value, output, mode);
        return output.toString();
    }

    private static void append(Object value, StringBuilder output, JsonSerializationMode mode) {
        if (value == null) {
            output.append("null");
        } else if (value instanceof String string) {
            quote(string, output);
        } else if (value instanceof Boolean bool) {
            output.append(bool);
        } else if (value instanceof Number number) {
            appendNumber(number, output, mode);
        } else if (value instanceof List<?> list) {
            output.append('[');
            for (int index = 0; index < list.size(); index++) {
                if (index > 0)
                    output.append(',');
                append(list.get(index), output, mode);
            }
            output.append(']');
        } else if (value instanceof Map<?, ?> map) {
            List<Map.Entry<String, Object>> entries = new ArrayList<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String)) {
                    throw invalid("JSON object keys must be strings");
                }
                @SuppressWarnings("unchecked")
                Map.Entry<String, Object> typed = (Map.Entry<String, Object>) (Map.Entry<?, ?>) entry;
                entries.add(typed);
            }
            entries.sort(Map.Entry.comparingByKey(CODE_POINT_ORDER));
            output.append('{');
            for (int index = 0; index < entries.size(); index++) {
                if (index > 0)
                    output.append(',');
                quote(entries.get(index).getKey(), output);
                output.append(':');
                append(entries.get(index).getValue(), output, mode);
            }
            output.append('}');
        } else {
            throw invalid("Unsupported JSON value type: " + value.getClass().getName());
        }
    }

    private static void appendNumber(Number number, StringBuilder output, JsonSerializationMode mode) {
        BigDecimal decimal;
        try {
            if (number instanceof BigDecimal value)
                decimal = value;
            else if (number instanceof BigInteger value)
                decimal = new BigDecimal(value);
            else if (number instanceof Byte || number instanceof Short || number instanceof Integer
                    || number instanceof Long)
                decimal = BigDecimal.valueOf(number.longValue());
            else if (number instanceof Double value) {
                if (!Double.isFinite(value))
                    throw invalid("Non-finite numbers are not valid JSON values");
                if (mode == JsonSerializationMode.CANONICAL_JSON
                        && Double.doubleToRawLongBits(value) == Double.doubleToRawLongBits(-0.0d))
                    throw invalid("Negative zero is not Canonical JSON");
                decimal = BigDecimal.valueOf(value);
            } else if (number instanceof Float value) {
                if (!Float.isFinite(value))
                    throw invalid("Non-finite numbers are not valid JSON values");
                if (mode == JsonSerializationMode.CANONICAL_JSON
                        && Float.floatToRawIntBits(value) == Float.floatToRawIntBits(-0.0f))
                    throw invalid("Negative zero is not Canonical JSON");
                decimal = new BigDecimal(Float.toString(value));
            } else {
                decimal = new BigDecimal(number.toString());
            }
        } catch (NumberFormatException exception) {
            throw CodecMatrixException.serializationException("Invalid JSON number", exception);
        }
        BigDecimal normalized = decimal.stripTrailingZeros();
        if (mode == JsonSerializationMode.CANONICAL_JSON) {
            if (normalized.scale() > 0) {
                throw invalid("Fractional numbers are not Canonical JSON");
            }
            if (normalized.signum() == 0 && decimal.signum() < 0) {
                throw invalid("Negative zero is not Canonical JSON");
            }
        }
        if (normalized.scale() <= 0) {
            BigInteger integer = normalized.toBigIntegerExact();
            if (mode == JsonSerializationMode.CANONICAL_JSON && integer.abs().compareTo(MAX_SAFE_INTEGER) > 0) {
                throw invalid("Integer outside the Canonical JSON range");
            }
            output.append(integer);
        } else {
            output.append(normalized.toPlainString());
        }
    }

    private static void quote(String value, StringBuilder output) {
        output.append('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
            case '"' -> output.append("\\\"");
            case '\\' -> output.append("\\\\");
            case '\b' -> output.append("\\b");
            case '\f' -> output.append("\\f");
            case '\n' -> output.append("\\n");
            case '\r' -> output.append("\\r");
            case '\t' -> output.append("\\t");
            default -> {
                if (character < 0x20)
                    output.append(String.format("\\u%04x", (int) character));
                else
                    output.append(character);
            }
            }
        }
        output.append('"');
    }

    private static int compareCodePoints(String left, String right) {
        int leftOffset = 0;
        int rightOffset = 0;
        while (leftOffset < left.length() && rightOffset < right.length()) {
            int comparison = Integer.compare(left.codePointAt(leftOffset), right.codePointAt(rightOffset));
            if (comparison != 0)
                return comparison;
            leftOffset += Character.charCount(left.codePointAt(leftOffset));
            rightOffset += Character.charCount(right.codePointAt(rightOffset));
        }
        return Integer.compare(left.length() - leftOffset, right.length() - rightOffset);
    }

    private static CodecMatrixException invalid(String message) {
        return CodecMatrixException.serializationException(message);
    }
}
