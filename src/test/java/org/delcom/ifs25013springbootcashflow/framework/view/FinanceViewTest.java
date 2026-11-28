package org.delcom.ifs25013springbootcashflow.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import org.delcom.ifs25013springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25013springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25013springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25013springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25013springbootcashflow.domain.entity.Role;
import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.entity.User;
import org.delcom.ifs25013springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25013springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25013springbootcashflow.usecase.FinanceUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceViewTest {

    private static final int USER_ID = 1;

    @TempDir
    Path tempDir;

    private FinanceUseCase useCase;

    @BeforeEach
    void setUp() {
        TransactionRepository repository = new TransactionRepository();
        useCase = new FinanceUseCase(repository);
        FinanceAiUseCase aiUseCase = new FinanceAiUseCase(new InMemoryFinanceAiService(), repository);
        MockVaadin.setup();
        AuthSession.login(new User(USER_ID, "andi", "hash", "Andi", Role.USER, null));
        UI.getCurrent().add(new FinanceView(useCase, new FinancePresenter(), new FileStorage(tempDir.toString()), aiUseCase));
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    void showsEmptyStateAndZeroBalanceInitially() {
        String status = _get(Paragraph.class).getText();

        assertTrue(status.contains("Data transaksi belum tersedia"));
        assertTrue(status.contains("Saldo: Rp 0.00"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void refreshShowsTransactionsAndBalance() throws Exception {
        useCase.addTransaction(USER_ID, "Gaji", 1_000L, TransactionType.INCOME);
        useCase.addTransaction(USER_ID, "Makan", 100L, TransactionType.EXPENSE);

        _click(_get(Button.class, spec -> spec.withText("Muat Ulang")));

        Grid<Transaction> grid = _get(Grid.class);
        assertEquals(2, grid.getListDataView().getItemCount());
        assertTrue(_get(Paragraph.class).getText().contains("Saldo: Rp 900.00"));
    }
}
