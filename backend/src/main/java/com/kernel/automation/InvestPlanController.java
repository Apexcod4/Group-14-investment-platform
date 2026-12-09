package com.kernel.automation;

import com.kernel.account.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for auto-invest plans.
 *
 * <p>A signed-in member can create plans for, and see or change plans of, their own portfolios only.
 * Anything else answers 404, so a member cannot tell whether someone else's plan exists.
 */
@RestController
@RequestMapping("/api/plans")
public class InvestPlanController {

    public record CreatePlanRequest(
            @NotNull Long portfolioId,
            @NotNull @Positive BigDecimal amount,
            @NotNull Frequency frequency,
            @NotNull LocalDateTime firstRun) {}

    public record PlanResponse(Long id, Long portfolioId, BigDecimal amount, Frequency frequency,
                               LocalDateTime nextRun, PlanStatus status, int failedRuns) {
        static PlanResponse from(InvestPlan p) {
            return new PlanResponse(p.getId(), p.getPortfolioId(), p.getAmount(), p.getFrequency(),
                    p.getNextRun(), p.getStatus(), p.getFailedRuns());
        }
    }

    private final InvestPlanService service;
    private final CurrentUser currentUser;
    private final JdbcTemplate jdbc;

    public InvestPlanController(InvestPlanService service, CurrentUser currentUser, JdbcTemplate jdbc) {
        this.service = service;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found.");
    }

    private void requireOwnsPortfolio(Authentication auth, Long portfolioId) {
        try {
            Long owner = jdbc.queryForObject("select user_id from portfolios where id = ?", Long.class, portfolioId);
            if (!currentUser.id(auth).equals(owner)) throw notFound();
        } catch (EmptyResultDataAccessException e) {
            throw notFound();
        }
    }

    private void requireOwnsPlan(Authentication auth, Long planId) {
        try {
            Long owner = jdbc.queryForObject(
                    "select p.user_id from invest_plans i join portfolios p on p.id = i.portfolio_id where i.id = ?",
                    Long.class, planId);
            if (!currentUser.id(auth).equals(owner)) throw notFound();
        } catch (EmptyResultDataAccessException e) {
            throw notFound();
        }
    }

    /** Every plan on the signed-in member's portfolios, soonest run first. */
    @GetMapping
    public java.util.List<PlanResponse> mine(Authentication auth) {
        java.util.List<Long> ids = jdbc.queryForList(
                "select i.id from invest_plans i join portfolios p on p.id = i.portfolio_id "
                        + "where p.user_id = ? order by i.next_run, i.id", Long.class, currentUser.id(auth));
        return ids.stream().map(id -> PlanResponse.from(service.get(id))).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse create(Authentication auth, @Valid @RequestBody CreatePlanRequest r) {
        requireOwnsPortfolio(auth, r.portfolioId());
        return PlanResponse.from(service.create(r.portfolioId(), r.amount(), r.frequency(), r.firstRun()));
    }

    @GetMapping("/{id}")
    public PlanResponse get(Authentication auth, @PathVariable Long id) {
        requireOwnsPlan(auth, id);
        return PlanResponse.from(service.get(id));
    }

    @PostMapping("/{id}/pause")
    public PlanResponse pause(Authentication auth, @PathVariable Long id) {
        requireOwnsPlan(auth, id);
        return PlanResponse.from(service.pause(id));
    }

    @PostMapping("/{id}/resume")
    public PlanResponse resume(Authentication auth, @PathVariable Long id) {
        requireOwnsPlan(auth, id);
        return PlanResponse.from(service.resume(id));
    }

    @PostMapping("/{id}/cancel")
    public PlanResponse cancel(Authentication auth, @PathVariable Long id) {
        requireOwnsPlan(auth, id);
        return PlanResponse.from(service.cancel(id));
    }
}
