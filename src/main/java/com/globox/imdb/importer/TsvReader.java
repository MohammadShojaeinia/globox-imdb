package com.globox.imdb.importer;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class TsvReader {
    static final String NULL_TOKEN = "\\N";

    private TsvReader() {
    }

    static void forEachRow(Path file, int minColumns, RowConsumer consumer) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Required TSV file not found: " + file);
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            if (reader.readLine() == null) {
                return;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                final String[] columns = line.split("\t", -1);
                if (columns.length < minColumns) {
                    continue;
                }
                consumer.accept(columns);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed reading file: " + file, e);
        }
    }

    public static String nullable(String value) {
        if (value == null || value.isBlank() || NULL_TOKEN.equals(value)) {
            return null;
        }
        return value;
    }

    public static Integer parseIntOrNull(String value) {
        final String normalized = nullable(value);
        if (normalized == null) {
            return null;
        }
        try {
            return Integer.valueOf(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static Double parseDoubleOrNull(String value) {
        final String normalized = nullable(value);
        if (normalized == null) {
            return null;
        }
        try {
            return Double.valueOf(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
