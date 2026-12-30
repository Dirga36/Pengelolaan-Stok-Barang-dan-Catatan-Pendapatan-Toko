package com.aplikasi_pengelolaan_dan_pencatatan.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.Locale;

public final class TimestampParser {

    private static final DateTimeFormatter SQLITE_TIMESTAMP_FORMAT =
            new DateTimeFormatterBuilder()
                    .appendPattern("uuuu-MM-dd HH:mm:ss")
                    .optionalStart()
                    .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
                    .optionalEnd()
                    .toFormatter(Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);

    private TimestampParser() {
    }

    public static Instant parseInstant(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException isoException) {
            try {
                return LocalDateTime.parse(value, SQLITE_TIMESTAMP_FORMAT).toInstant(ZoneOffset.UTC);
            } catch (DateTimeParseException sqliteException) {
                sqliteException.addSuppressed(isoException);
                throw sqliteException;
            }
        }
    }
}
