package com.assetloan.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.asset.AssetStatus;
import com.assetloan.common.exception.BadRequestException;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.common.exception.NotFoundException;
import com.assetloan.loan.dto.CreateLoanRequest;
import com.assetloan.loan.dto.LoanResponse;
import com.assetloan.user.Role;
import com.assetloan.user.User;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
    /** "Hari ini" dikunci ke 16 Des 2026 agar aturan tanggal teruji deterministik. */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-16T02:00:00Z"), ZONE);
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @Mock
    private LoanRequestRepository loanRepository;
    @Mock
    private AssetRepository assetRepository;

    private LoanService service;
    private User borrower;
    private User admin;
    private Asset asset;

    @BeforeEach
    void setUp() {
        service = new LoanService(loanRepository, assetRepository, CLOCK);
        borrower = withId(new User("budi", "hash", "Budi", Role.USER, NOW), 2L);
        admin = withId(new User("admin", "hash", "Admin", Role.ADMIN, NOW), 1L);
        asset = withId(new Asset("LPT-001", "Laptop", "Laptop", AssetStatus.AVAILABLE, NOW), 10L);
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private CreateLoanRequest request(LocalDate borrow, LocalDate ret) {
        return new CreateLoanRequest(10L, borrow, ret, "Presentasi klien");
    }

    @Test
    void submitSavesPendingLoanWhenRangeIsFree() {
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));
        when(loanRepository.existsOverlap(eq(10L), any(), any(), eq(LoanStatus.BLOCKING), isNull()))
                .thenReturn(false);
        when(loanRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 99L));

        LoanResponse response = service.submit(borrower, request(TODAY, TODAY.plusDays(2)));

        assertThat(response.status()).isEqualTo(LoanStatus.PENDING);
        assertThat(response.id()).isEqualTo(99L);
    }

    @Test
    void submitRejectsReturnDateBeforeBorrowDate() {
        assertThatThrownBy(() -> service.submit(borrower, request(TODAY.plusDays(3), TODAY.plusDays(1))))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Tanggal kembali tidak boleh lebih awal dari tanggal pinjam");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void submitRejectsBorrowDateInThePast() {
        assertThatThrownBy(() -> service.submit(borrower, request(TODAY.minusDays(1), TODAY)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Tanggal pinjam tidak boleh di masa lalu");
    }

    @Test
    void submitAllowsSameDayBorrowAndReturn() {
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));
        when(loanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoanResponse response = service.submit(borrower, request(TODAY, TODAY));

        assertThat(response.borrowDate()).isEqualTo(response.returnDate());
    }

    @Test
    void submitMeasuresPurposeAfterTrimming() {
        CreateLoanRequest padded = new CreateLoanRequest(10L, TODAY, TODAY, "   ab    ");

        assertThatThrownBy(() -> service.submit(borrower, padded))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Keperluan harus 5 sampai 255 karakter");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void submitRejectsUnknownAsset() {
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(borrower, request(TODAY, TODAY)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void submitRejectsUnavailableAsset() {
        asset.update("LPT-001", "Laptop", "Laptop", AssetStatus.UNAVAILABLE, NOW);
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));

        assertThatThrownBy(() -> service.submit(borrower, request(TODAY, TODAY)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("tidak tersedia");
    }

    @Test
    void submitRejectsOverlappingRange() {
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));
        when(loanRepository.existsOverlap(eq(10L), any(), any(), eq(LoanStatus.BLOCKING), isNull()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.submit(borrower, request(TODAY, TODAY.plusDays(2))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("rentang tanggal");
        verify(loanRepository, never()).save(any());
    }

    @Test
    void approveRechecksOverlapAgainstOtherApprovedLoansOnly() {
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY, TODAY.plusDays(1), "x", NOW), 5L);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));
        when(loanRepository.existsOverlap(10L, TODAY, TODAY.plusDays(1), List.of(LoanStatus.APPROVED), 5L))
                .thenReturn(true);

        assertThatThrownBy(() -> service.approve(5L, admin, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("sudah disetujui");
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.PENDING);
    }

    @Test
    void approveNormalizesBlankNoteToNull() {
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY, TODAY, "x", NOW), 5L);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));

        LoanResponse response = service.approve(5L, admin, "   ");

        assertThat(response.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(response.adminNote()).isNull();
        assertThat(response.decidedBy()).isEqualTo("Admin");
    }

    @Test
    void approveRejectsWhenAssetBecameUnavailable() {
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY, TODAY, "x", NOW), 5L);
        asset.update("LPT-001", "Laptop", "Laptop", AssetStatus.UNAVAILABLE, NOW);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));
        when(assetRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(asset));

        assertThatThrownBy(() -> service.approve(5L, admin, null)).isInstanceOf(ConflictException.class);
    }

    @Test
    void approveRejectsRequestWhosePeriodIsOver() {
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY.minusDays(5), TODAY.minusDays(1), "x", NOW), 5L);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> service.approve(5L, admin, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("sudah lewat");
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.PENDING);
    }

    @Test
    void approvingAnAlreadyDecidedLoanReportsItsStatusFirst() {
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY, TODAY, "x", NOW), 5L);
        loan.approve(admin, null, NOW);
        asset.update("LPT-001", "Laptop", "Laptop", AssetStatus.UNAVAILABLE, NOW);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> service.approve(5L, admin, null))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Pengajuan berstatus Disetujui tidak dapat disetujui");
    }

    @Test
    void borrowerCannotCancelSomeoneElsesRequest() {
        User other = withId(new User("siti", "hash", "Siti", Role.USER, NOW), 3L);
        LoanRequest loan = withId(LoanRequest.submit(borrower, asset, TODAY, TODAY, "x", NOW), 5L);
        when(loanRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> service.cancel(5L, other)).isInstanceOf(NotFoundException.class);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.PENDING);
    }

    @Test
    void searchTranslatesTheOverdueFilterAndSearchText() {
        when(loanRepository.search(any(), any(), any(), any())).thenReturn(org.springframework.data.domain.Page.empty());

        service.search(LoanFilter.OVERDUE, "  Budi ", -3, 999);

        org.mockito.ArgumentCaptor<org.springframework.data.domain.Pageable> page =
                org.mockito.ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        verify(loanRepository).search(eq(LoanStatus.APPROVED), eq(TODAY), eq("%budi%"), page.capture());
        assertThat(page.getValue().getPageNumber()).isZero();
        assertThat(page.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void decisionOnUnknownLoanIsNotFound() {
        when(loanRepository.findByIdForUpdate(anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reject(404L, admin, "x")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.markReturned(404L)).isInstanceOf(NotFoundException.class);
    }
}
