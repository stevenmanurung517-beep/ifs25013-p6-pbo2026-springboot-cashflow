package org.delcom.ifs25013springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionTest {

    @Test
    void shortConstructorSetsDefaults() {
        Transaction transaction = new Transaction(1, 10, "Gaji", 5_000_000L, TransactionType.INCOME);

        assertEquals(1, transaction.getId());
        assertEquals(10, transaction.getUserId());
        assertEquals("Gaji", transaction.getDescription());
        assertEquals(5_000_000L, transaction.getAmount());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertNull(transaction.getProofPath());
        assertNotNull(transaction.getCreatedAt());
    }

    @Test
    void fullConstructorKeepsAllFieldsAndNullDescriptionBecomesEmpty() {
        LocalDateTime created = LocalDateTime.of(2026, 11, 1, 8, 0);
        Transaction full = new Transaction(2, 10, "Makan", 25_000L, TransactionType.EXPENSE, "proofs/a.png", created);
        assertEquals("proofs/a.png", full.getProofPath());
        assertEquals(created, full.getCreatedAt());

        Transaction nullDescription = new Transaction(3, 10, null, 1L, TransactionType.EXPENSE, null, created);
        assertEquals("", nullDescription.getDescription());
    }

    @Test
    void incomeAddsAndExpenseSubtractsInSignedAmount() {
        Transaction income = new Transaction(1, 1, "Gaji", 100L, TransactionType.INCOME);
        Transaction expense = new Transaction(2, 1, "Belanja", 40L, TransactionType.EXPENSE);

        assertTrue(income.isIncome());
        assertEquals(100L, income.signedAmount());
        assertFalse(expense.isIncome());
        assertEquals(-40L, expense.signedAmount());
    }

    @Test
    void changeMethodsUpdateFields() {
        Transaction transaction = new Transaction(1, 1, "Lama", 10L, TransactionType.EXPENSE);

        transaction.changeDescription("Baru");
        transaction.changeAmount(99L);
        transaction.changeType(TransactionType.INCOME);
        transaction.changeProofPath("proofs/x.png");

        assertEquals("Baru", transaction.getDescription());
        assertEquals(99L, transaction.getAmount());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals("proofs/x.png", transaction.getProofPath());

        transaction.changeDescription(null);
        assertEquals("", transaction.getDescription());
        transaction.changeProofPath(null);
        assertNull(transaction.getProofPath());
    }
}
