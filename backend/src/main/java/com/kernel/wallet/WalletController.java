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

    /** Longest reference a caller may send. With our prefix added it must still fit the 80-character column. */
    static final int MAX_REFERENCE = 40;

    /**
     * Adds money to the wallet. Amount is in naira, e.g. 5000.
     * Send the same {@code reference} again to retry safely: it will not credit twice.
     * It is stored with the member's id in front, so two members can use the same one, and nobody can take a
     * reference that Kernel needs for someone else's plan or purchase.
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
        if (reference != null && reference.length() > MAX_REFERENCE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A reference can have at most " + MAX_REFERENCE + " characters");
        }
        Long userId = currentUser.id(auth);
        String ref = reference == null || reference.isBlank()
                ? "FUND-" + UUID.randomUUID()
                : "FUND-U" + userId + "-" + reference;
        return walletService.credit(userId, amount, ref);
    }

    @GetMapping("/transactions")
    public List<WalletTransaction> history(Authentication auth) {
        return walletService.getHistory(currentUser.id(auth));
    }
}