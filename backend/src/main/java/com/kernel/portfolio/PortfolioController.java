package com.kernel.portfolio;

import com.kernel.account.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in member's portfolios. Creating one pays for it from their wallet. */
@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {

    public record ItemRequest(@NotBlank String symbol, @NotNull BigDecimal amount) {}

    public record CreateRequest(@NotBlank @Size(max = 120) String name, @NotEmpty List<@Valid ItemRequest> items,
                                /* true when the member chose the asset themselves; left out means Kernel suggested it */
                                boolean ownPick) {}

    private final PortfolioService service;
    private final CurrentUser currentUser;

    public PortfolioController(PortfolioService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioService.PortfolioView create(Authentication auth, @Valid @RequestBody CreateRequest r) {
        List<PortfolioService.Item> items = r.items().stream()
                .map(i -> new PortfolioService.Item(i.symbol(), i.amount())).toList();
        return service.create(currentUser.id(auth), r.name(), items, r.ownPick());
    }

    @GetMapping
    public List<PortfolioService.PortfolioView> mine(Authentication auth) {
        return service.mine(currentUser.id(auth));
    }

    @GetMapping("/{id}/performance")
    public PortfolioService.Performance performance(Authentication auth, @PathVariable Long id) {
        return service.performance(currentUser.id(auth), id);
    }

    @GetMapping("/{id}")
    public PortfolioService.PortfolioView get(Authentication auth, @PathVariable Long id) {
        return service.get(currentUser.id(auth), id);
    }
}
