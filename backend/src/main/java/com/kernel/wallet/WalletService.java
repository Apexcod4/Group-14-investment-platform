package com.kernel.wallet;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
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

    public Wallet createWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(userId)));
    }

    public Wallet getWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    // ADD money
    @Transactional
    public WalletTransaction credit(Long userId, BigDecimal amount, String reference) {

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount must be greater than zero");
        }

        Optional<WalletTransaction> existing =
                transactionRepository.findByReference(reference);
        if (existing.isPresent()) {
            return existing.get();               // same reference twice = do nothing
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));

        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);

        return transactionRepository.save(new WalletTransaction(
                wallet.getId(), "CREDIT", amount, reference, "COMPLETED"));
    }

    // TAKE money out
    @Transactional
    public WalletTransaction debit(Long userId, BigDecimal amount, String reference) {

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Amount must be greater than zero");
        }

        Optional<WalletTransaction> existing =
                transactionRepository.findByReference(reference);
        if (existing.isPresent()) {
            return existing.get();
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Insufficient funds");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        walletRepository.save(wallet);

        return transactionRepository.save(new WalletTransaction(
                wallet.getId(), "DEBIT", amount, reference, "COMPLETED"));
    }

    public boolean canAfford(Long userId, BigDecimal amount) {
        return walletRepository.findByUserId(userId)
                .map(wallet -> wallet.getBalance().compareTo(amount) >= 0)
                .orElse(false);
    }

    public List<WalletTransaction> getHistory(Long userId) {
        Wallet wallet = getWallet(userId);
        return transactionRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId());
    }
}