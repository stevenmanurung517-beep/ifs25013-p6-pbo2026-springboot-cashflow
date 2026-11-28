package org.delcom.ifs25013springbootcashflow.usecase;

import org.delcom.ifs25013springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25013springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25013springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25013springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceAiUseCaseTest {

    private InMemoryFinanceAiService aiService;
    private TransactionRepository repository;
    private FinanceAiUseCase useCase;

    @BeforeEach
    void setUp() {
        aiService = new InMemoryFinanceAiService();
        repository = new TransactionRepository();
        useCase = new FinanceAiUseCase(aiService, repository);
    }

    @Test
    void generateTransactionsRejectsBlankPrompt() {
        assertThrows(ValidationException.class, () -> useCase.generateTransactions(null));
        assertThrows(ValidationException.class, () -> useCase.generateTransactions("   "));
    }

    @Test
    void generateTransactionsDelegatesToAiService() throws DomainException {
        List<AiGeneratedTransaction> result = useCase.generateTransactions(" gaji ");

        assertEquals(2, result.size());
        assertEquals("Pemasukan AI: gaji", result.get(0).description());
    }

    @Test
    void generateTransactionsPropagatesAiFailure() {
        aiService.setSimulateFailure(true);

        assertThrows(DomainException.class, () -> useCase.generateTransactions("x"));
    }

    @Test
    void saveGeneratedTransactionsPersistsEveryItem() throws ValidationException {
        List<AiGeneratedTransaction> items = List.of(
                new AiGeneratedTransaction("Gaji", 100L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan", 10L, TransactionType.EXPENSE));

        List<Transaction> saved = useCase.saveGeneratedTransactions(5, items);

        assertEquals(2, saved.size());
        assertEquals(2, repository.findByUserId(5).size());
    }

    @Test
    void saveGeneratedTransactionsRejectsEmptyList() {
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(1, null));
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(1, List.of()));
    }
}
