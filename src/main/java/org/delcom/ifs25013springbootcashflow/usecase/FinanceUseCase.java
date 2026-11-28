package org.delcom.ifs25013springbootcashflow.usecase;

import org.delcom.ifs25013springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25013springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25013springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25013springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25013springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25013springbootcashflow.domain.repository.ITransactionRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Use case yang menangani logika bisnis aplikasi cashflow.
 * Tidak melakukan I/O — hanya memproses data dan melempar checked exception
 * domain jika operasi tidak valid atau data tidak ditemukan.
 */
public class FinanceUseCase {

    private static final String ENTITY_NAME = "Transaksi";

    /** Ringkasan keuangan satu pengguna. */
    public record Summary(int count, long totalIncome, long totalExpense, long balance) {
    }

    /** Port repository yang di-inject dari luar (Dependency Inversion). */
    private final ITransactionRepository transactionRepository;

    public FinanceUseCase(ITransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /** Mengambil semua transaksi milik satu pengguna, terbaru di atas. */
    public List<Transaction> getTransactionsByUser(int userId) {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    /**
     * Mengambil transaksi pengguna dengan pencarian keterangan, filter tipe, dan urutan.
     * Keyword kosong/null diabaikan. Filter/sort null memakai default (semua + terbaru).
     */
    public List<Transaction> listTransactions(
            int userId,
            String keyword,
            TransactionTypeFilter typeFilter,
            SortOption sortOption
    ) {
        TransactionTypeFilter filter = typeFilter == null ? TransactionTypeFilter.ALL : typeFilter;
        SortOption sort = sortOption == null ? SortOption.NEWEST_FIRST : sortOption;

        Stream<Transaction> stream = transactionRepository.findByUserId(userId).stream()
                .filter(filter::matches);

        if (keyword != null && !keyword.isBlank()) {
            String lowerKeyword = keyword.trim().toLowerCase();
            stream = stream.filter(item -> item.getDescription().toLowerCase().contains(lowerKeyword));
        }

        return stream.sorted(sort.comparator()).toList();
    }

    /** Mengambil semua transaksi yang tersedia (admin). */
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    /** Saldo pengguna: total pemasukan dikurangi total pengeluaran. */
    public long getBalance(int userId) {
        return transactionRepository.findByUserId(userId).stream()
                .mapToLong(Transaction::signedAmount)
                .sum();
    }

    /** Ringkasan jumlah transaksi, pemasukan, pengeluaran, dan saldo. */
    public Summary getSummary(int userId) {
        List<Transaction> items = transactionRepository.findByUserId(userId);
        long income = items.stream()
                .filter(Transaction::isIncome)
                .mapToLong(Transaction::getAmount)
                .sum();
        long expense = items.stream()
                .filter(item -> !item.isIncome())
                .mapToLong(Transaction::getAmount)
                .sum();
        return new Summary(items.size(), income, expense, income - expense);
    }

    /** Menambahkan transaksi baru; jumlah berupa teks angka dari form. */
    public Transaction addTransaction(int userId, String description, String amountText, TransactionType type)
            throws ValidationException {
        return addTransaction(userId, description, parseAmount(amountText), type);
    }

    /** Menambahkan transaksi baru setelah validasi. */
    public Transaction addTransaction(int userId, String description, long amount, TransactionType type)
            throws ValidationException {
        validateDescription(description);
        validateAmount(amount);
        validateType(type);
        return transactionRepository.save(userId, description.trim(), amount, type);
    }

    /** Menghapus transaksi berdasarkan ID; melempar exception jika ID tidak valid / tidak ditemukan. */
    public void removeTransaction(int id) throws EntityNotFoundException, ValidationException {
        validateId(id);
        boolean deleted = transactionRepository.deleteById(id);
        if (!deleted) {
            throw new EntityNotFoundException(ENTITY_NAME, id);
        }
    }

    /** Menghapus transaksi milik pengguna tertentu. */
    public void removeTransactionForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwnedTransaction(userId, id);
        removeTransaction(transaction.getId());
    }

    /**
     * Mengubah keterangan, jumlah, tipe, dan/atau bukti transaksi.
     * Parameter {@code null} berarti field tersebut tidak diubah
     * (kecuali {@code clearProof=true} untuk menghapus bukti).
     */
    public void updateTransaction(
            int id,
            String description,
            String amountText,
            TransactionType type,
            String proofPath,
            boolean clearProof
    ) throws EntityNotFoundException, ValidationException {
        validateId(id);
        Optional<Transaction> found = transactionRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException(ENTITY_NAME, id);
        }
        Transaction transaction = found.get();
        applyUpdates(transaction, description, amountText, type, proofPath, clearProof);
        transactionRepository.update(transaction);
    }

    public void updateTransactionForUser(
            int userId,
            int id,
            String description,
            String amountText,
            TransactionType type,
            String proofPath,
            boolean clearProof
    ) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwnedTransaction(userId, id);
        applyUpdates(transaction, description, amountText, type, proofPath, clearProof);
        transactionRepository.update(transaction);
    }

    /** Mencari transaksi pengguna yang keterangannya mengandung kata kunci (case-insensitive), terbaru di atas. */
    public List<Transaction> searchTransactions(int userId, String keyword) {
        return listTransactions(userId, keyword, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    /** Mengurutkan transaksi pengguna sesuai kriteria {@link SortOption} yang dipilih. */
    public List<Transaction> sortTransactions(int userId, SortOption option) {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, option);
    }

    /**
     * Mengubah teks jumlah menjadi bilangan bulat positif.
     * Pemisah ribuan yang benar (mis. {@code 1.000.000} atau {@code 1,000,000}) diabaikan;
     * teks lain yang bukan angka ditolak.
     */
    static long parseAmount(String amountText) throws ValidationException {
        if (amountText == null || amountText.isBlank()) {
            throw new ValidationException("Jumlah tidak boleh kosong");
        }
        String cleaned = amountText.trim();
        if (cleaned.matches("\\d{1,3}([.,]\\d{3})+")) {
            cleaned = cleaned.replaceAll("[.,]", "");
        }
        if (!cleaned.matches("\\d{1,18}")) {
            throw new ValidationException("Jumlah harus berupa angka");
        }
        return Long.parseLong(cleaned);
    }

    private Transaction requireOwnedTransaction(int userId, int id)
            throws EntityNotFoundException, ValidationException {
        validateId(id);
        Optional<Transaction> found = transactionRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException(ENTITY_NAME, id);
        }
        Transaction transaction = found.get();
        if (transaction.getUserId() != userId) {
            throw new ValidationException("Transaksi tidak milik pengguna ini");
        }
        return transaction;
    }

    private void applyUpdates(
            Transaction transaction,
            String description,
            String amountText,
            TransactionType type,
            String proofPath,
            boolean clearProof
    ) throws ValidationException {
        if (description != null) {
            validateDescription(description);
            transaction.changeDescription(description.trim());
        }
        if (amountText != null) {
            long amount = parseAmount(amountText);
            validateAmount(amount);
            transaction.changeAmount(amount);
        }
        if (type != null) {
            transaction.changeType(type);
        }
        if (clearProof) {
            transaction.changeProofPath(null);
        } else if (proofPath != null) {
            transaction.changeProofPath(proofPath);
        }
    }

    private static void validateId(int id) throws ValidationException {
        if (id <= 0) {
            throw new ValidationException("ID transaksi tidak valid");
        }
    }

    private static void validateDescription(String description) throws ValidationException {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Keterangan tidak boleh kosong");
        }
    }

    private static void validateAmount(long amount) throws ValidationException {
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0");
        }
    }

    private static void validateType(TransactionType type) throws ValidationException {
        if (type == null) {
            throw new ValidationException("Tipe transaksi harus dipilih");
        }
    }
}
