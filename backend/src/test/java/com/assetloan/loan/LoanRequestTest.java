package com.assetloan.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetStatus;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.user.Role;
import com.assetloan.user.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class LoanRequestTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 16, 9, 0);
    private final User borrower = new User("budi", "hash", "Budi", Role.USER, NOW);
    private final User admin = new User("admin", "hash", "Admin", Role.ADMIN, NOW);
    private final Asset asset = new Asset("LPT-001", "Laptop", "Laptop", AssetStatus.AVAILABLE, NOW);

    private LoanRequest pending() {
        return LoanRequest.submit(borrower, asset, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22),
                "Presentasi", NOW);
    }

    @Test
    void newRequestStartsAsPending() {
        assertThat(pending().getStatus()).isEqualTo(LoanStatus.PENDING);
    }

    @Test
    void approveRecordsDecisionDetails() {
        LoanRequest loan = pending();

        loan.approve(admin, "Ambil di ruang IT", NOW);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.APPROVED);
        assertThat(loan.getAdminNote()).isEqualTo("Ambil di ruang IT");
        assertThat(loan.getDecidedBy()).isSameAs(admin);
        assertThat(loan.getDecidedAt()).isEqualTo(NOW);
    }

    @Test
    void rejectRecordsNote() {
        LoanRequest loan = pending();

        loan.reject(admin, "Dipakai audit", NOW);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.REJECTED);
        assertThat(loan.getAdminNote()).isEqualTo("Dipakai audit");
    }

    @Test
    void approvedLoanCanBeMarkedReturned() {
        LoanRequest loan = pending();
        loan.approve(admin, null, NOW);

        loan.markReturned(NOW.plusDays(3));

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(loan.getReturnedAt()).isEqualTo(NOW.plusDays(3));
    }

    @Test
    void pendingLoanCannotBeMarkedReturned() {
        assertThatThrownBy(() -> pending().markReturned(NOW))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Menunggu");
    }

    @Test
    void decidedLoanCannotBeDecidedAgain() {
        LoanRequest loan = pending();
        loan.approve(admin, null, NOW);

        assertThatThrownBy(() -> loan.approve(admin, null, NOW)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> loan.reject(admin, "x", NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void pendingLoanCanBeCancelledByItsBorrower() {
        LoanRequest loan = pending();

        loan.cancel(NOW);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.CANCELLED);
        assertThat(loan.getCancelledAt()).isEqualTo(NOW);
    }

    @Test
    void decidedLoanCannotBeCancelled() {
        LoanRequest loan = pending();
        loan.approve(admin, null, NOW);

        assertThatThrownBy(() -> loan.cancel(NOW))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Pengajuan berstatus Disetujui tidak dapat dibatalkan");
    }

    @Test
    void overdueMeansApprovedWithReturnDateInThePast() {
        LoanRequest loan = pending(); // kembali 22 Des
        assertThat(loan.isOverdueOn(LocalDate.of(2026, 12, 23))).isFalse(); // belum disetujui

        loan.approve(admin, null, NOW);
        assertThat(loan.isOverdueOn(LocalDate.of(2026, 12, 22))).isFalse(); // hari terakhir masih boleh
        assertThat(loan.isOverdueOn(LocalDate.of(2026, 12, 23))).isTrue();

        loan.markReturned(NOW);
        assertThat(loan.isOverdueOn(LocalDate.of(2026, 12, 23))).isFalse();
    }

    @Test
    void rejectedLoanCannotBeReturned() {
        LoanRequest loan = pending();
        loan.reject(admin, "x", NOW);

        assertThatThrownBy(() -> loan.markReturned(NOW)).isInstanceOf(ConflictException.class);
    }
}
