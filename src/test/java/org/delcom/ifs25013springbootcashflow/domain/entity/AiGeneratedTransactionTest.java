package org.delcom.ifs25013springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiGeneratedTransactionTest {

    @Test
    void trimsDescriptionAndKeepsValues() {
        AiGeneratedTransaction item = new AiGeneratedTransaction("  Gaji  ", 5_000L, TransactionType.INCOME);

        assertEquals("Gaji", item.description());
        assertEquals(5_000L, item.amount());
        assertEquals(TransactionType.INCOME, item.type());
    }

    @Test
    void rejectsBlankOrNullDescription() {
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction(null, 1L, TransactionType.INCOME));
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("   ", 1L, TransactionType.INCOME));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("A", 0L, TransactionType.INCOME));
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("A", -5L, TransactionType.EXPENSE));
    }

    @Test
    void rejectsNullType() {
        assertThrows(IllegalArgumentException.class, () -> new AiGeneratedTransaction("A", 1L, null));
    }
}
