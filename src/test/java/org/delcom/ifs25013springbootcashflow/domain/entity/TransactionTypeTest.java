package org.delcom.ifs25013springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TransactionTypeTest {

    @Test
    void labelsAreReadable() {
        assertEquals("Pemasukan", TransactionType.INCOME.label());
        assertEquals("Pengeluaran", TransactionType.EXPENSE.label());
    }

    @Test
    void parseAcceptsEnglishAndIndonesianNames() {
        assertEquals(TransactionType.INCOME, TransactionType.parse("income"));
        assertEquals(TransactionType.INCOME, TransactionType.parse(" Pemasukan "));
        assertEquals(TransactionType.EXPENSE, TransactionType.parse("EXPENSE"));
        assertEquals(TransactionType.EXPENSE, TransactionType.parse("pengeluaran"));
    }

    @Test
    void parseReturnsNullForUnknownOrNull() {
        assertNull(TransactionType.parse(null));
        assertNull(TransactionType.parse("lainnya"));
        assertNull(TransactionType.parse(""));
    }
}
