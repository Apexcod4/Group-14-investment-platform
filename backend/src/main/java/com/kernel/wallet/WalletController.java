package com.kernel.wallet;

import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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

    /** Lowest amount a user can add in one go (from the Sprint 1 acceptance criteria). */
    static final BigDecimal MIN_FUNDING = new BigDecimal("100");

    /**
     * Adds money to the wallet. Amount is in naira, e.g. 5000.
     * Send the same {@code reference} again to retry safely: it will not credit twice.
     * TODO (payment gateway): when a real gateway exists, the reference comes from it, not from here.
     * TODO (after login exists): take the user from the session instead of a request parameter.
     */
    @PostMapping("/fund")
    public WalletTransaction fund(@RequestParam Long userId,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam(required = false) String reference) {
        if (amount.compareTo(MIN_FUNDING) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The minimum amount you can add is NGN " + MIN_FUNDING.toPlainString());
        }
        String ref = reference == null || reference.isBlank() ? "FUND-" + UUID.randomUUID() : reference;
        return walletService.credit(userId, amount, ref);
    }

    @GetMapping("/transactions")
    public List<WalletTransaction> history(@RequestParam Long userId) {
        return walletService.getHistory(userId);
    }
}