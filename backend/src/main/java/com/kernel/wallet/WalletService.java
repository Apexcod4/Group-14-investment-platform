package com.kernel.wallet;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.kernel.common.Formatting;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public WalletService(WalletRepository walletRepository,
                         TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Wallet createWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(userId)));
    }

    public Wallet getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    /** The most one transaction can move. Keeps amounts well inside what the database column can hold. */
    static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    /** Naira has two decimal places (kobo). Anything finer would be silently rounded in the database. */
    private static void requireValidAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount must be greater than zero");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The most you can move at once is NGN " + Formatting.money(MAX_AMOUNT));
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount can have at most 2 decimal places");
        }
    }

    /**
     * A repeated reference means "this request was already processed", so return the original
     * transaction. A reference that was used for a different transaction, or in someone else's
     * wallet, is a mistake by the caller, so refuse it rather than pretend the new request happened.
     */
    private Optional<WalletTransaction> findDuplicate(Wallet wallet, String reference, String type, BigDecimal amount) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reference is required");
        }
        Optional<WalletTransaction> existing = transactionRepository.findByReference(reference);
        existing.ifPresent(tx -> {
            if (!tx.getWalletId().equals(wallet.getId()) || !tx.getType().equals(type) || tx.getAmount().compareTo(amount) != 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Reference " + reference + " was already used for a different transaction");
            }
        });
        return existing;
    }

    // ADD money
    @Transactional
    public WalletTransaction credit(Long userId, BigDecimal amount, String reference) {

        requireValidAmount(amount);

        // Lock first: two copies of one request then queue up, and the second finds the first one's record.
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));
        Optional<WalletTransaction> existing =
                findDuplicate(wallet, reference, WalletTransaction.TYPE_CREDIT, amount);
        if (existing.isPresent()) {
            return existing.get();               // same reference twice = do nothing
        }

        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);

        return transactionRepository.save(new WalletTransaction(
                wallet.getId(), WalletTransaction.TYPE_CREDIT, amount, reference, "COMPLETED"));
    }

    // TAKE money out
    @Transactional
    public WalletTransaction debit(Long userId, BigDecimal amount, String reference) {

        requireValidAmount(amount);

        // Lock first: two copies of one request then queue up, and the second finds the first one's record.
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));
        Optional<WalletTransaction> existing =
                findDuplicate(wallet, reference, WalletTransaction.TYPE_DEBIT, amount);
        if (existing.isPresent()) {
            return existing.get();
        }

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Insufficient funds");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        walletRepository.save(wallet);

        return transactionRepository.save(new WalletTransaction(
                wallet.getId(), WalletTransaction.TYPE_DEBIT, amount, reference, "COMPLETED"));
    }

    /**
     * Takes money out if the wallet can cover it, and answers whether it did.
     *
     * <p>The check happens after the row is locked. Checking first and locking second would let a top-up land in
     * between, and Hibernate would then save the older balance it already had in memory, losing the top-up.
     */
    @Transactional
    public boolean debitIfAffordable(Long userId, BigDecimal amount, String reference) {
        boolean affordable = walletRepository.findByUserIdForUpdate(userId)
                .map(wallet -> wallet.getBalance().compareTo(amount) >= 0)
                .orElse(false);
        if (affordable) {
            debit(userId, amount, reference);
        }
        return affordable;
    }

    public List<WalletTransaction> getHistory(Long userId) {
        Wallet wallet = getWallet(userId);
        return transactionRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId());
    }
}