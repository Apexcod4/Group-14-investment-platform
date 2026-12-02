package com.kernel.wallet;

import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping("/create")
    public Wallet create(@RequestParam Long userId) {
        return walletService.createWallet(userId);
    }

    @GetMapping
    public Wallet get(@RequestParam Long userId) {
        return walletService.getWallet(userId);
    }

    @PostMapping("/fund")                        // amount in naira, e.g. 5000
    public WalletTransaction fund(@RequestParam Long userId,
                                  @RequestParam BigDecimal amount) {
        String reference = "TEST-" + UUID.randomUUID();
        return walletService.credit(userId, amount, reference);
    }

    @GetMapping("/transactions")
    public List<WalletTransaction> history(@RequestParam Long userId) {
        return walletService.getHistory(userId);
    }
}