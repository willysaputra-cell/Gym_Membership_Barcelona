package com.gymbarcelona.ui;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

/** Format tampilan bahasa Indonesia: tanggal, rupiah, dan kategori. */
public final class Fmt {
    private static final String[] MONTH_SHORT = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
    private static final String[] MONTH_LONG = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
    private static final String[] DAY_SHORT = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
    private static final DecimalFormat NUMBER;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        NUMBER = new DecimalFormat("#,##0", symbols);
    }

    private Fmt() { }

    /** 11 Des 2026 */
    public static String dateShort(LocalDate d) {
        if (d == null) return "—";
        return String.format("%02d %s %d", d.getDayOfMonth(), MONTH_SHORT[d.getMonthValue() - 1], d.getYear());
    }

    /** 11 Desember 2026 */
    public static String dateLong(LocalDate d) {
        if (d == null) return "—";
        return String.format("%02d %s %d", d.getDayOfMonth(), MONTH_LONG[d.getMonthValue() - 1], d.getYear());
    }

    /** Membaca "11 Desember 2026" atau "11 Des 2026"; null bila tidak valid. */
    public static LocalDate parse(String text) {
        if (text == null) return null;
        String[] parts = text.trim().split("\\s+");
        if (parts.length != 3) return null;
        try {
            int day = Integer.parseInt(parts[0]);
            int year = Integer.parseInt(parts[2]);
            for (int i = 0; i < 12; i++) {
                if (MONTH_LONG[i].equalsIgnoreCase(parts[1]) || MONTH_SHORT[i].equalsIgnoreCase(parts[1])) {
                    return LocalDate.of(year, i + 1, day);
                }
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }

    public static String dayShort(LocalDate d) {
        return DAY_SHORT[d.getDayOfWeek().getValue() - 1];
    }

    /** 175.000 */
    public static String number(BigDecimal amount) {
        return NUMBER.format(amount == null ? BigDecimal.ZERO : amount);
    }

    /** Rp175.000 */
    public static String rupiah(BigDecimal amount) {
        return "Rp" + number(amount);
    }

    /** Label sumbu grafik: 0, 500 rb, 1,0 jt. */
    public static String axis(double value) {
        if (value <= 0) return "0";
        if (value >= 1_000_000) return String.format(Locale.ROOT, "%.1f", value / 1_000_000).replace('.', ',') + " jt";
        return Math.round(value / 1000) + " rb";
    }

    /** LAKI_LAKI → Laki-laki, dan seterusnya. */
    public static String category(String code) {
        if (code == null) return "—";
        return switch (code) {
            case "LAKI_LAKI" -> "Laki-laki";
            case "PEREMPUAN" -> "Perempuan";
            case "SEMUA" -> "Semua";
            default -> code;
        };
    }

    /** Laki-laki → LAKI_LAKI, dan seterusnya. */
    public static String categoryCode(String label) {
        if (label == null) return null;
        return switch (label) {
            case "Laki-laki" -> "LAKI_LAKI";
            case "Perempuan" -> "PEREMPUAN";
            case "Semua" -> "SEMUA";
            default -> null;
        };
    }

    public static String initial(String name) {
        return (name == null || name.isBlank()) ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
