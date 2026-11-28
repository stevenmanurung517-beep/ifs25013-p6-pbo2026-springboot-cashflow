package org.delcom.ifs25013springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortOptionTest {

    private static Transaction tx(int id, String description, long amount, LocalDateTime createdAt) {
        return new Transaction(id, 1, description, amount, TransactionType.EXPENSE, null, createdAt);
    }

    @Test
    void sortsByNewestAndOldest() {
        LocalDateTime older = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime newer = LocalDateTime.of(2026, 1, 2, 8, 0);
        List<Transaction> items = new ArrayList<>();
        items.add(tx(1, "Lama", 10L, older));
        items.add(tx(2, "Baru", 10L, newer));

        items.sort(SortOption.NEWEST_FIRST.comparator());
        assertEquals("Baru", items.get(0).getDescription());

        items.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals("Lama", items.get(0).getDescription());
    }

    @Test
    void sameTimestampFallsBackToId() {
        LocalDateTime same = LocalDateTime.of(2026, 1, 1, 8, 0);
        List<Transaction> items = new ArrayList<>();
        items.add(tx(1, "Pertama", 10L, same));
        items.add(tx(2, "Kedua", 10L, same));

        items.sort(SortOption.NEWEST_FIRST.comparator());
        assertEquals(2, items.get(0).getId());
        items.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals(1, items.get(0).getId());
    }

    @Test
    void sortsByAmount() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 8, 0);
        List<Transaction> items = new ArrayList<>();
        items.add(tx(1, "Kecil", 10L, now));
        items.add(tx(2, "Besar", 500L, now));

        items.sort(SortOption.AMOUNT_DESC.comparator());
        assertEquals("Besar", items.get(0).getDescription());

        items.sort(SortOption.AMOUNT_ASC.comparator());
        assertEquals("Kecil", items.get(0).getDescription());
    }

    @Test
    void sortsByDescriptionIgnoringCase() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 8, 0);
        List<Transaction> items = new ArrayList<>();
        items.add(tx(1, "beta", 10L, now));
        items.add(tx(2, "Alpha", 10L, now));

        items.sort(SortOption.DESCRIPTION_ASC.comparator());
        assertEquals("Alpha", items.get(0).getDescription());

        items.sort(SortOption.DESCRIPTION_DESC.comparator());
        assertEquals("beta", items.get(0).getDescription());
    }

    @Test
    void labelsAreReadable() {
        assertEquals("Terbaru", SortOption.NEWEST_FIRST.label());
        assertEquals("Terlama", SortOption.OLDEST_FIRST.label());
        assertEquals("Jumlah terbesar", SortOption.AMOUNT_DESC.label());
        assertEquals("Jumlah terkecil", SortOption.AMOUNT_ASC.label());
        assertEquals("Keterangan A-Z", SortOption.DESCRIPTION_ASC.label());
        assertEquals("Keterangan Z-A", SortOption.DESCRIPTION_DESC.label());
    }
}
