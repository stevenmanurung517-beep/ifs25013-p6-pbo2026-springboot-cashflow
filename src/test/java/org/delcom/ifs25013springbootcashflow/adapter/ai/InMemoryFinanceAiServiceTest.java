package org.delcom.ifs25013springbootcashflow.adapter.ai;

import org.delcom.ifs25013springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25013springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryFinanceAiServiceTest {

    @Test
    void returnsDefaultTransactionsWhenNoCannedResponse() throws DomainException {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService();

        List<AiGeneratedTransaction> result = service.generateTransactions("  gaji dan makan  ");

        assertEquals(2, result.size());
        assertEquals("Pemasukan AI: gaji dan makan", result.get(0).description());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }

    @Test
    void returnsCannedResponsesFromConstructorAndAdder() throws DomainException {
        InMemoryFinanceAiService fromList = new InMemoryFinanceAiService(
                List.of(new AiGeneratedTransaction("Bonus", 100L, TransactionType.INCOME)));
        assertEquals(1, fromList.generateTransactions("x").size());

        InMemoryFinanceAiService withNull = new InMemoryFinanceAiService(null);
        withNull.addCannedResponse("Kopi", 15_000L, TransactionType.EXPENSE);
        List<AiGeneratedTransaction> result = withNull.generateTransactions("x");
        assertEquals(1, result.size());
        assertEquals("Kopi", result.get(0).description());
    }

    @Test
    void rejectsBlankPrompt() {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService();

        assertThrows(ValidationException.class, () -> service.generateTransactions(null));
        assertThrows(ValidationException.class, () -> service.generateTransactions("   "));
    }

    @Test
    void simulatesFailure() {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService();
        service.setSimulateFailure(true);

        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }
}
