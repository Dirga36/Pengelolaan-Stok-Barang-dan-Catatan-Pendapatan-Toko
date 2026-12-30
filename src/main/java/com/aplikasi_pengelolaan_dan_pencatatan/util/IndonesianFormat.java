package com.aplikasi_pengelolaan_dan_pencatatan.util;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public final class IndonesianFormat {

    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIAN);

    private IndonesianFormat() {
    }

    public static String formatRupiah(long amount) {
        return "Rp " + formatAngka(amount);
    }

    public static String formatAngka(long value) {
        return NumberFormat.getIntegerInstance(INDONESIAN).format(value);
    }

    public static String formatTanggal(LocalDate date) {
        return Objects.requireNonNull(date, "Tanggal wajib diisi.").format(DATE_FORMAT);
    }
}
