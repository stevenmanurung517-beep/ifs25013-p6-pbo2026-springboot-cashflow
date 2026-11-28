package org.delcom.ifs25013springbootcashflow.usecase;

import org.delcom.ifs25013springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25013springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25013springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceUseCaseTest {

    private static final int USER = 1;

    private TransactionRepository repository;
    private FinanceUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepository();
        useCase = new FinanceUseCase(repository);
    }

    @Test
    void addTransactionTrimsDescriptionAndSaves() throws ValidationException {
        Transaction saved = useCase.addTransaction(USER, "  Gaji  ", 1_000L, TransactionType.INCOME);

        assertEquals("Gaji", saved.getDescription());
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void addTransactionFromTextParsesAmount() throws ValidationException {
        assertEquals(5_000L, useCase.addTransaction(USER, "A", "5000", TransactionType.INCOME).getAmount());
        assertEquals(1_500_000L, useCase.addTransaction(USER, "B", "1.500.000", TransactionType.INCOME).getAmount());
        assertEquals(2_500L, useCase.addTransaction(USER, "C", "2,500", TransactionType.EXPENSE).getAmount());
    }

    @Test
    void addTransactionValidatesInput() {
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, null, 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "  ", 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", 0L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", -1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", 1L, null));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", (String) null, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", "  ", TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", "abc", TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", "-5", TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "A", "0", TransactionType.INCOME));
    }

    @Test
    void parseAmountHandlesFormats() throws ValidationException {
        assertEquals(10L, FinanceUseCase.parseAmount(" 10 "));
        assertEquals(1_000L, FinanceUseCase.parseAmount("1.000"));
        assertThrows(ValidationException.class, () -> FinanceUseCase.parseAmount("1.5"));
        assertThrows(ValidationException.class, () -> FinanceUseCase.parseAmount("1234567890123456789"));
    }

    @Test
    void balanceAndSummaryCountIncomeMinusExpense() throws ValidationException {
        useCase.addTransaction(USER, "Gaji", 1_000L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Bonus", 500L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Makan", 300L, TransactionType.EXPENSE);
        useCase.addTransaction(2, "Orang lain", 9_999L, TransactionType.INCOME);

        assertEquals(1_200L, useCase.getBalance(USER));
        FinanceUseCase.Summary summary = useCase.getSummary(USER);
        assertEquals(3, summary.count());
        assertEquals(1_500L, summary.totalIncome());
        assertEquals(300L, summary.totalExpense());
        assertEquals(1_200L, summary.balance());
        assertEquals(0L, useCase.getBalance(99));
    }

    @Test
    void listTransactionsDefaultsToNewestFirst() throws ValidationException {
        useCase.addTransaction(USER, "Pertama", 1L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Kedua", 1L, TransactionType.INCOME);

        List<Transaction> byDefault = useCase.getTransactionsByUser(USER);
        assertEquals("Kedua", byDefault.get(0).getDescription());

        List<Transaction> withNulls = useCase.listTransactions(USER, null, null, null);
        assertEquals(2, withNulls.size());
        assertEquals("Kedua", withNulls.get(0).getDescription());
    }

    @Test
    void listTransactionsFiltersByKeywordAndType() throws ValidationException {
        useCase.addTransaction(USER, "Gaji Bulanan", 1_000L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Makan Siang", 20L, TransactionType.EXPENSE);

        assertEquals(1, useCase.listTransactions(USER, "gaji", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST).size());
        assertEquals(2, useCase.listTransactions(USER, "   ", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST).size());
        assertEquals(1, useCase.listTransactions(USER, null, TransactionTypeFilter.EXPENSE, SortOption.NEWEST_FIRST).size());
        assertEquals(1, useCase.listTransactions(USER, null, TransactionTypeFilter.INCOME, SortOption.NEWEST_FIRST).size());
        assertEquals(1, useCase.searchTransactions(USER, "makan").size());
        assertTrue(useCase.searchTransactions(USER, "tidak ada").isEmpty());
    }

    @Test
    void sortTransactionsUsesOption() throws ValidationException {
        useCase.addTransaction(USER, "Kecil", 10L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Besar", 900L, TransactionType.INCOME);

        assertEquals("Besar", useCase.sortTransactions(USER, SortOption.AMOUNT_DESC).get(0).getDescription());
        assertEquals("Kecil", useCase.sortTransactions(USER, SortOption.AMOUNT_ASC).get(0).getDescription());
    }

    @Test
    void getAllTransactionsReturnsEveryUsersData() throws ValidationException {
        useCase.addTransaction(1, "A", 1L, TransactionType.INCOME);
        useCase.addTransaction(2, "B", 1L, TransactionType.INCOME);

        assertEquals(2, useCase.getAllTransactions().size());
    }

    @Test
    void removeTransactionDeletesOrThrows() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "A", 1L, TransactionType.INCOME);

        useCase.removeTransaction(saved.getId());
        assertTrue(repository.findAll().isEmpty());

        assertThrows(EntityNotFoundException.class, () -> useCase.removeTransaction(saved.getId()));
        assertThrows(ValidationException.class, () -> useCase.removeTransaction(0));
    }

    @Test
    void removeTransactionForUserChecksOwnership() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "A", 1L, TransactionType.INCOME);

        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(2, saved.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.removeTransactionForUser(USER, 999));
        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(USER, -1));

        useCase.removeTransactionForUser(USER, saved.getId());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void updateTransactionAppliesProvidedFields() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "Lama", 10L, TransactionType.EXPENSE);

        useCase.updateTransaction(saved.getId(), " Baru ", "2.000", TransactionType.INCOME, "proofs/a.png", false);

        Transaction updated = repository.findById(saved.getId()).orElseThrow();
        assertEquals("Baru", updated.getDescription());
        assertEquals(2_000L, updated.getAmount());
        assertEquals(TransactionType.INCOME, updated.getType());
        assertEquals("proofs/a.png", updated.getProofPath());
    }

    @Test
    void updateTransactionSkipsNullFieldsAndCanClearProof() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "Lama", 10L, TransactionType.EXPENSE);
        saved.changeProofPath("proofs/a.png");

        useCase.updateTransaction(saved.getId(), null, null, null, null, false);
        assertEquals("Lama", saved.getDescription());
        assertEquals(10L, saved.getAmount());
        assertEquals("proofs/a.png", saved.getProofPath());

        useCase.updateTransaction(saved.getId(), null, null, null, "ignored.png", true);
        assertNull(saved.getProofPath());
    }

    @Test
    void updateTransactionValidates() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "A", 10L, TransactionType.EXPENSE);

        assertThrows(ValidationException.class, () -> useCase.updateTransaction(0, "A", "1", null, null, false));
        assertThrows(EntityNotFoundException.class, () -> useCase.updateTransaction(999, "A", "1", null, null, false));
        assertThrows(ValidationException.class, () -> useCase.updateTransaction(saved.getId(), " ", "1", null, null, false));
        assertThrows(ValidationException.class, () -> useCase.updateTransaction(saved.getId(), "A", "abc", null, null, false));
        assertThrows(ValidationException.class, () -> useCase.updateTransaction(saved.getId(), "A", "0", null, null, false));
    }

    @Test
    void updateTransactionForUserChecksOwnership() throws Exception {
        Transaction saved = useCase.addTransaction(USER, "A", 10L, TransactionType.EXPENSE);

        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(2, saved.getId(), "B", null, null, null, false));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.updateTransactionForUser(USER, 999, "B", null, null, null, false));

        useCase.updateTransactionForUser(USER, saved.getId(), "B", "20", TransactionType.INCOME, null, false);
        Transaction updated = repository.findById(saved.getId()).orElseThrow();
        assertEquals("B", updated.getDescription());
        assertEquals(20L, updated.getAmount());
        assertEquals(TransactionType.INCOME, updated.getType());
    }
}
