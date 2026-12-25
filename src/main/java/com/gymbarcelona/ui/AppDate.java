package com.gymbarcelona.ui;

import java.time.LocalDate;

public final class AppDate {

    private static final boolean MODE_SIMULASI = true;

    private static final LocalDate TANGGAL_SIMULASI =
            LocalDate.of(2027, 1, 26);

    private AppDate() {
    }

    public static LocalDate today() {
        return MODE_SIMULASI
                ? TANGGAL_SIMULASI
                : LocalDate.now();
    }
}