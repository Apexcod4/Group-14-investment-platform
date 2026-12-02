package com.kernel.wallet;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController                                  // "this class answers web requests with data"
@RequestMapping("/api/wallet")                   // every address here starts with /api/wallet
public class WalletController {

    private final WalletService walletService;   // the cashier

    public WalletController(WalletService walletService) {
        this.walletService = walletService;      // Spring gives us the cashier
    }

    @PostMapping("/create")                      // POST /api/wallet/create?userId=1
    public Wallet create(@RequestParam Long userId) {
        return walletService.createWallet(userId);
    }

    @GetMapping                                  // GET /api/wallet?userId=1
    public Wallet get(@RequestParam Long userId) {
        return walletService.getWallet(userId);  // returns the wallet and balance
    }

    @PostMapping("/fund")                        // POST /api/wallet/fund?userId=1&amount=500000
    public WalletTransaction fund(@RequestParam Long userId,
                                  @RequestParam long amount) {
        String reference = "TEST-" + UUID.randomUUID(); // a random unique code each time
        return walletService.credit(userId, amount, reference, "Test-mode funding");
    }

    @GetMapping("/transactions")                 // GET /api/wallet/transactions?userId=1
    public List<WalletTransaction> history(@RequestParam Long userId) {
        return walletService.getHistory(userId); // the bank statement
    }
}