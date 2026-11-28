package org.delcom.ifs25013springbootcashflow.adapter.presenter;

import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinancePresenterTest {

    private FinancePresenter presenter;
    private Transaction income;
    private Transaction expense;

    @BeforeEach
    void setUp() {
        presenter = new FinancePresenter();
        LocalDateTime created = LocalDateTime.of(2026, 11, 1, 8, 5);
        income = new Transaction(1, 1, "Gaji", 1_000_000L, TransactionType.INCOME, null, created);
        expense = new Transaction(2, 1, "Makan", 25_000L, TransactionType.EXPENSE, null, created);
    }

    @Test
    void formatMoneyUsesThousandsSeparatorAndTwoDecimals() {
        assertEquals("Rp 1,000,000.00", presenter.formatMoney(1_000_000L));
        assertEquals("Rp 0.00", presenter.formatMoney(0L));
        assertEquals("-Rp 1,500.00", presenter.formatMoney(-1_500L));
    }

    @Test
    void formatTransactionFollowsModuleExample() {
        assertEquals("[1] Gaji | Rp 1,000,000.00 | [Pemasukan]", presenter.format(income));
        assertEquals("[2] Makan | Rp 25,000.00 | [Pengeluaran]", presenter.format(expense));
    }

    @Test
    void formatCreatedAtAndBalance() {
        assertEquals("01/11/2026 08:05", presenter.formatCreatedAt(income));
        assertEquals("Saldo: Rp 4,975,000.00", presenter.formatBalance(4_975_000L));
    }

    @Test
    void showTransactionsListsItemsOrEmptyMessage() {
        assertEquals(
                "Daftar Transaksi:\n[1] Gaji | Rp 1,000,000.00 | [Pemasukan]\n[2] Makan | Rp 25,000.00 | [Pengeluaran]",
                presenter.showTransactions(List.of(income, expense)));
        assertEquals("Daftar Transaksi:\n- Data transaksi belum tersedia!", presenter.showTransactions(List.of()));
    }

    @Test
    void showSearchResultsListsItemsOrEmptyMessage() {
        assertEquals("Hasil Pencarian: \"gaji\"\n[1] Gaji | Rp 1,000,000.00 | [Pemasukan]",
                presenter.showSearchResults(List.of(income), "gaji"));
        assertEquals("Hasil Pencarian: \"x\"\n- Transaksi tidak ditemukan!",
                presenter.showSearchResults(List.of(), "x"));
    }

    @Test
    void messageHelpers() {
        assertEquals("Berhasil menambah transaksi: [1] Gaji | Rp 1,000,000.00 | [Pemasukan]",
                presenter.showAddSuccess(income));
        assertEquals("Berhasil menghapus transaksi.", presenter.showRemoveSuccess());
        assertEquals("[!] Gagal menghapus transaksi dengan ID: 7.", presenter.showRemoveFailed(7));
        assertEquals("Berhasil mengubah transaksi.", presenter.showUpdateSuccess());
        assertEquals("[!] Gagal mengubah transaksi dengan ID: 7.", presenter.showUpdateFailed(7));
        assertEquals("[!] ID tidak valid!", presenter.showInvalidId());
        assertEquals("[!] Salah", presenter.showValidationError("Salah"));
    }
}
