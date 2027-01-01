package com.kernel.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class WalletServiceTest {

    private WalletRepository wallets;
    private TransactionRepository transactions;
    private WalletService service;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallets = mock(WalletRepository.class);
        transactions = mock(TransactionRepository.class);
        service = new WalletService(wallets, transactions);

        wallet = new Wallet(7L);
        ReflectionTestUtils.setField(wallet, "id", 1L);
        wallet.setBalance(new BigDecimal("1000.00"));
        when(wallets.findByUserIdForUpdate(7L)).thenReturn(Optional.of(wallet));
        when(transactions.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static int statusOf(Throwable t) {
        return ((ResponseStatusException) t).getStatusCode().value();
    }

    @Test
    void creditAddsToBalanceAndRecordsATransaction() {
        WalletTransaction tx = service.credit(7L, new BigDecimal("250.50"), "REF-1");

        assertThat(wallet.getBalance()).isEqualByComparingTo("1250.50");
        assertThat(tx.getType()).isEqualTo(WalletTransaction.TYPE_CREDIT);
        assertThat(tx.getReference()).isEqualTo("REF-1");
        assertThat(tx.getWalletId()).isEqualTo(1L);
    }

    @Test
    void sameReferenceTwiceDoesNotCreditTwice() {
        WalletTransaction first = new WalletTransaction(1L, WalletTransaction.TYPE_CREDIT,
                new BigDecimal("250"), "REF-1", "COMPLETED");
        when(transactions.findByReference("REF-1")).thenReturn(Optional.of(first));

        WalletTransaction again = service.credit(7L, new BigDecimal("250"), "REF-1");

        assertThat(again).isSameAs(first);
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
        verify(transactions, never()).save(any());
    }

    @Test
    void referenceAlreadyUsedForADifferentTransactionIsRefused() {
        WalletTransaction credit = new WalletTransaction(1L, WalletTransaction.TYPE_CREDIT,
                new BigDecimal("250"), "REF-1", "COMPLETED");
        when(transactions.findByReference("REF-1")).thenReturn(Optional.of(credit));

        assertThatThrownBy(() -> service.debit(7L, new BigDecimal("250"), "REF-1"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(409));
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void debitTakesMoneyOut() {
        WalletTransaction tx = service.debit(7L, new BigDecimal("400"), "REF-2");

        assertThat(wallet.getBalance()).isEqualByComparingTo("600.00");
        assertThat(tx.getType()).isEqualTo(WalletTransaction.TYPE_DEBIT);
    }

    @Test
    void debitMoreThanTheBalanceIsRefusedAndLeavesTheBalanceAlone() {
        assertThatThrownBy(() -> service.debit(7L, new BigDecimal("1000.01"), "REF-3"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(400))
                .hasMessageContaining("Insufficient funds");
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
        verify(transactions, never()).save(any());
    }

    @Test
    void debitingTheWholeBalanceIsAllowed() {
        service.debit(7L, new BigDecimal("1000"), "REF-4");
        assertThat(wallet.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void badAmountsAreRefused() {
        for (String bad : new String[] {"0", "-5", "10.001"}) {
            assertThatThrownBy(() -> service.credit(7L, new BigDecimal(bad), "REF-X"))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(statusOf(e)).isEqualTo(400));
        }
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void aMissingReferenceIsRefused() {
        assertThatThrownBy(() -> service.credit(7L, BigDecimal.TEN, " "))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(400));
    }

    @Test
    void unknownWalletIsNotFound() {
        when(wallets.findByUserIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.credit(99L, BigDecimal.TEN, "REF-5"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(404));
    }

    @Test
    void debitIfAffordableTakesMoneyOnlyWhenTheBalanceCoversIt() {
        when(wallets.findByUserIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThat(service.debitIfAffordable(7L, new BigDecimal("1000.01"), "REF-6")).isFalse();
        assertThat(service.debitIfAffordable(99L, BigDecimal.ONE, "REF-7")).isFalse();
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");

        assertThat(service.debitIfAffordable(7L, new BigDecimal("1000"), "REF-8")).isTrue();
        assertThat(wallet.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void anAmountTooLargeForTheDatabaseIsRefused() {
        for (String huge : new String[] {"1000000000.01", "1e16", "1e1000000"}) {
            assertThatThrownBy(() -> service.credit(7L, new BigDecimal(huge), "REF-9"))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(e -> assertThat(statusOf(e)).isEqualTo(400));
        }
    }

    @Test
    void aReferenceFromAnotherWalletIsRefusedAndNotReturned() {
        WalletTransaction someoneElses = new WalletTransaction(2L, WalletTransaction.TYPE_CREDIT,
                new BigDecimal("250"), "REF-1", "COMPLETED");
        when(transactions.findByReference("REF-1")).thenReturn(Optional.of(someoneElses));

        assertThatThrownBy(() -> service.credit(7L, new BigDecimal("250"), "REF-1"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(statusOf(e)).isEqualTo(409));
        assertThat(wallet.getBalance()).isEqualByComparingTo("1000.00");
    }
}
