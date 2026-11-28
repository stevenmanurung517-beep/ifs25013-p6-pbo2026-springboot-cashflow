package org.delcom.ifs25013springbootcashflow.domain.entity;

import java.util.Locale;

/**
 * Jenis transaksi keuangan: pemasukan menambah saldo, pengeluaran mengurangi saldo.
 */
public enum TransactionType {
    INCOME,
    EXPENSE;

    /** Label singkat untuk ditampilkan di UI. */
    public String label() {
        return switch (this) {
            case INCOME -> "Pemasukan";
            case EXPENSE -> "Pengeluaran";
        };
    }

    /** Mengubah teks (INCOME / Pemasukan / EXPENSE / Pengeluaran) menjadi enum; null jika tidak dikenal. */
    public static TransactionType parse(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        if (normalized.equals("INCOME") || normalized.equals("PEMASUKAN")) {
            return INCOME;
        }
        if (normalized.equals("EXPENSE") || normalized.equals("PENGELUARAN")) {
            return EXPENSE;
        }
        return null;
    }
}
