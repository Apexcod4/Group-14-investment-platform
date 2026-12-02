package com.kernel.wallet;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

@Service                                         // "this class holds business rules"
public class WalletService {

    private final WalletRepository walletRepository;           // our clerk for wallets
    private final TransactionRepository transactionRepository; // our clerk for statement lines

    public WalletService(WalletRepository walletRepository,
                         TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;              // Spring hands us the clerks
        this.transactionRepository = transactionRepository;    // automatically
    }

    // Make a wallet for a user (or return the one they already have)
    public Wallet createWallet(Long userId) {
        return walletRepository.findByUserId(userId)           // look for an existing wallet
                .orElseGet(() -> walletRepository.save(new Wallet(userId))); // none? make one
    }

    // Get a user's wallet, or send back a "404 not found" error
    public Wallet getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    // ADD money
    @Transactional                               // all-or-nothing: if anything fails, undo everything
    public WalletTransaction credit(Long userId, long amount,
                                    String reference, String description) {

        if (amount <= 0) {                       // can't add zero or negative money
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount must be greater than zero");
        }

        Optional<WalletTransaction> existing =
                transactionRepository.findByReference(reference);
        if (existing.isPresent()) {              // this reference was already used?
            return existing.get();               // then do nothing; never add the money twice
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId) // get wallet, locked
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));

        wallet.setBalance(wallet.getBalance() + amount);       // new balance = old + amount
        walletRepository.save(wallet);                         // save the new balance

        return transactionRepository.save(new WalletTransaction( // write the statement line
                wallet.getId(), "CREDIT", amount,
                wallet.getBalance(), reference, description));
    }

    // TAKE money out (Member D's part will call this when a user invests)
    @Transactional
    public WalletTransaction debit(Long userId, long amount,
                                   String reference, String description) {

        if (amount <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount must be greater than zero");
        }

        Optional<WalletTransaction> existing =
                transactionRepository.findByReference(reference);
        if (existing.isPresent()) {
            return existing.get();               // already done, don't take money twice
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));

        if (wallet.getBalance() < amount) {      // not enough money?
            throw new ResponseStatusException(   // this is your "low funds notice"
                    HttpStatus.BAD_REQUEST, "Insufficient funds");
        }

        wallet.setBalance(wallet.getBalance() - amount);       // new balance = old - amount
        walletRepository.save(wallet);

        return transactionRepository.save(new WalletTransaction(
                wallet.getId(), "DEBIT", amount,
                wallet.getBalance(), reference, description));
    }

    // Yes/no: can this user afford this amount? (others can call this)
    public boolean canAfford(Long userId, long amount) {
        return walletRepository.findByUserId(userId)
                .map(wallet -> wallet.getBalance() >= amount)  // true if balance is enough
                .orElse(false);                                // no wallet = false
    }

    // The bank statement: every line for this user, newest first
    public List<WalletTransaction> getHistory(Long userId) {
        Wallet wallet = getWallet(userId);                     // find their wallet first
        return transactionRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId());
    }
}