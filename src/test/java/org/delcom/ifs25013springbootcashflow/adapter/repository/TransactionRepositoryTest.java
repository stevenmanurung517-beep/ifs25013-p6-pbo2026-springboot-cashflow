package org.delcom.ifs25013springbootcashflow.adapter.repository;

import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionRepositoryTest {

    private TransactionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepository();
    }

    @Test
    void saveGeneratesIncrementingIds() {
        Transaction first = repository.save(1, "Gaji", 100L, TransactionType.INCOME);
        Transaction second = repository.save(1, "Makan", 10L, TransactionType.EXPENSE);

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(2, repository.findAll().size());
    }

    @Test
    void findByUserIdFiltersByOwner() {
        repository.save(1, "A", 1L, TransactionType.INCOME);
        repository.save(2, "B", 1L, TransactionType.INCOME);
        repository.save(1, "C", 1L, TransactionType.EXPENSE);

        assertEquals(2, repository.findByUserId(1).size());
        assertEquals(1, repository.findByUserId(2).size());
        assertTrue(repository.findByUserId(99).isEmpty());
    }

    @Test
    void findByIdUpdateAndDelete() {
        Transaction saved = repository.save(1, "A", 5L, TransactionType.INCOME);

        assertTrue(repository.findById(saved.getId()).isPresent());
        assertTrue(repository.findById(999).isEmpty());

        saved.changeAmount(50L);
        repository.update(saved);
        assertEquals(50L, repository.findById(saved.getId()).orElseThrow().getAmount());

        assertTrue(repository.deleteById(saved.getId()));
        assertFalse(repository.deleteById(saved.getId()));
    }

    @Test
    void saveEntityAndFindBy() {
        repository.save(new Transaction(10, 1, "Manual", 7L, TransactionType.EXPENSE));

        assertEquals(1, repository.findBy(item -> item.getDescription().equals("Manual")).size());
        assertTrue(repository.findBy(item -> item.getAmount() > 100L).isEmpty());
    }
}
