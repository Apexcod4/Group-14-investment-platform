package com.kernel.wallet;

import com.kernel.account.CurrentUser;
import org.springframework.security.core.Authentication;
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

    private final CurrentUser currentUser;

    public WalletController(WalletService walletService, CurrentUser currentUser) {
        this.walletService = walletService;
        this.currentUser = currentUser;
    }

    @PostMapping("/create")
    public Wallet create(Authentication auth) {
        return walletService.createWallet(currentUser.id(auth));
    }

    @GetMapping
    public Wallet get(Authentication auth) {
        return walletService.getWallet(currentUser.id(auth));
    }

    /** Lowest amount a user can add in one go (from the Sprint 1 acceptance criteria). */
    static final BigDecimal MIN_FUNDING = new BigDecimal("100");

    /**
     * Adds money to the wallet. Amount is in naira, e.g. 5000.
     * Send the same {@code reference} again to retry safely: it will not credit twice.
     * TODO (payment gateway): when a real gateway exists, the reference comes from it, not from here.
     * The wallet is always the signed-in member's own.
     */
    @PostMapping("/fund")
    public WalletTransaction fund(Authentication auth,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam(required = false) String reference) {
        if (amount.compareTo(MIN_FUNDING) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The minimum amount you can add is NGN " + MIN_FUNDING.toPlainString());
        }
        String ref = reference == null || reference.isBlank() ? "FUND-" + UUID.randomUUID() : reference;
        return walletService.credit(currentUser.id(auth), amount, ref);
    }

    @GetMapping("/transactions")
    public List<WalletTransaction> history(Authentication auth) {
        return walletService.getHistory(currentUser.id(auth));
    }
}