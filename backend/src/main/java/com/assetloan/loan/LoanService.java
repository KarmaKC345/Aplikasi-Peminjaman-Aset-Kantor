package com.assetloan.loan;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.common.exception.BadRequestException;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.common.exception.NotFoundException;
import com.assetloan.loan.dto.CreateLoanRequest;
import com.assetloan.common.PageResponse;
import com.assetloan.loan.dto.LoanResponse;
import com.assetloan.loan.dto.LoanSummary;
import com.assetloan.user.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seluruh aturan bisnis peminjaman.
 *
 * <p>Urutan penguncian selalu pengajuan → aset, agar dua transaksi tidak saling menunggu (deadlock).
 */
@Service
public class LoanService {

    /** Sama dengan @Size di CreateLoanRequest, tetapi diukur setelah spasi di tepi dibuang. */
    static final int MIN_PURPOSE_LENGTH = 5;

    private final LoanRequestRepository loanRepository;
    private final AssetRepository assetRepository;
    private final Clock clock;

    public LoanService(LoanRequestRepository loanRepository, AssetRepository assetRepository, Clock clock) {
        this.loanRepository = loanRepository;
        this.assetRepository = assetRepository;
        this.clock = clock;
    }

    static final int MAX_PAGE_SIZE = 50;
    static final int MAX_QUERY_LENGTH = 100;

    /** Tabel admin: difilter, dicari, dan dibagi per halaman di database, terbaru di atas. */
    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> search(LoanFilter filter, String query, int page, int size) {
        LocalDate today = today();
        LoanStatus status = switch (filter) {
            case ALL -> null;
            case OVERDUE -> LoanStatus.APPROVED;
            default -> LoanStatus.valueOf(filter.name());
        };
        LocalDate returnBefore = filter == LoanFilter.OVERDUE ? today : null;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<LoanRequest> result = loanRepository.search(status, returnBefore, likePattern(query), pageable);
        return PageResponse.of(result.map(loan -> LoanResponse.from(loan, today)));
    }

    @Transactional(readOnly = true)
    public LoanSummary summary() {
        Map<LoanStatus, Long> perStatus = new EnumMap<>(LoanStatus.class);
        for (Object[] row : loanRepository.countPerStatus()) {
            perStatus.put((LoanStatus) row[0], (Long) row[1]);
        }
        long all = perStatus.values().stream().mapToLong(Long::longValue).sum();
        return new LoanSummary(all,
                perStatus.getOrDefault(LoanStatus.PENDING, 0L),
                perStatus.getOrDefault(LoanStatus.APPROVED, 0L),
                perStatus.getOrDefault(LoanStatus.REJECTED, 0L),
                perStatus.getOrDefault(LoanStatus.RETURNED, 0L),
                perStatus.getOrDefault(LoanStatus.CANCELLED, 0L),
                loanRepository.countByStatusAndReturnDateBefore(LoanStatus.APPROVED, today()));
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> listByUser(User user) {
        LocalDate today = today();
        return loanRepository.findByUserIdWithDetails(user.getId()).stream()
                .map(loan -> LoanResponse.from(loan, today))
                .toList();
    }

    @Transactional
    public LoanResponse submit(User borrower, CreateLoanRequest request) {
        validateDates(request.borrowDate(), request.returnDate());
        String purpose = request.purpose().trim();
        if (purpose.length() < MIN_PURPOSE_LENGTH) {
            throw new BadRequestException("Keperluan harus 5 sampai 255 karakter");
        }

        Asset asset = assetRepository.findByIdForUpdate(request.assetId())
                .orElseThrow(() -> new NotFoundException("Aset tidak ditemukan"));
        if (!asset.isAvailable()) {
            throw new ConflictException("Aset sedang tidak tersedia untuk dipinjam");
        }
        ensureNoOverlap(asset, request.borrowDate(), request.returnDate(), LoanStatus.BLOCKING, null,
                "Aset sudah diajukan atau dipinjam pada rentang tanggal tersebut. Pilih tanggal lain.");

        LoanRequest loan = LoanRequest.submit(borrower, asset, request.borrowDate(), request.returnDate(),
                purpose, now());
        return toResponse(loanRepository.save(loan));
    }

    @Transactional
    public LoanResponse approve(Long loanId, User admin, String note) {
        LoanRequest loan = lockLoan(loanId);
        loan.ensureCanBeApproved();
        if (loan.getReturnDate().isBefore(LocalDate.now(clock))) {
            throw new ConflictException("Periode peminjaman sudah lewat. Tolak pengajuan ini.");
        }
        Asset asset = assetRepository.findByIdForUpdate(loan.getAsset().getId())
                .orElseThrow(() -> new NotFoundException("Aset tidak ditemukan"));
        if (!asset.isAvailable()) {
            throw new ConflictException("Aset berstatus Tidak Tersedia. Ubah status aset sebelum menyetujui.");
        }
        // Dicek ulang di titik persetujuan: kondisi bisa berubah sejak pengajuan dibuat.
        ensureNoOverlap(asset, loan.getBorrowDate(), loan.getReturnDate(), List.of(LoanStatus.APPROVED),
                loan.getId(), "Bentrok dengan peminjaman lain yang sudah disetujui pada rentang tanggal ini.");
        loan.approve(admin, normalizeNote(note), now());
        return toResponse(loan);
    }

    @Transactional
    public LoanResponse reject(Long loanId, User admin, String note) {
        LoanRequest loan = lockLoan(loanId);
        loan.reject(admin, normalizeNote(note), now());
        return toResponse(loan);
    }

    @Transactional
    public LoanResponse markReturned(Long loanId) {
        LoanRequest loan = lockLoan(loanId);
        loan.markReturned(now());
        return toResponse(loan);
    }

    /**
     * Peminjam membatalkan pengajuannya sendiri. Pengajuan milik orang lain dijawab "tidak ditemukan",
     * bukan "dilarang", agar keberadaannya tidak terungkap.
     */
    @Transactional
    public LoanResponse cancel(Long loanId, User requester) {
        LoanRequest loan = lockLoan(loanId);
        if (!loan.isOwnedBy(requester)) {
            throw new NotFoundException("Pengajuan tidak ditemukan");
        }
        loan.cancel(now());
        return toResponse(loan);
    }

    private LoanResponse toResponse(LoanRequest loan) {
        return LoanResponse.from(loan, today());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String likePattern(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String trimmed = query.trim();
        String limited = trimmed.length() > MAX_QUERY_LENGTH ? trimmed.substring(0, MAX_QUERY_LENGTH) : trimmed;
        return "%" + limited.toLowerCase(Locale.ROOT) + "%";
    }

    private void validateDates(LocalDate borrowDate, LocalDate returnDate) {
        if (returnDate.isBefore(borrowDate)) {
            throw new BadRequestException("Tanggal kembali tidak boleh lebih awal dari tanggal pinjam");
        }
        if (borrowDate.isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Tanggal pinjam tidak boleh di masa lalu");
        }
    }

    private void ensureNoOverlap(Asset asset, LocalDate borrowDate, LocalDate returnDate,
                                 Collection<LoanStatus> statuses, Long excludeLoanId, String message) {
        if (loanRepository.existsOverlap(asset.getId(), borrowDate, returnDate, statuses, excludeLoanId)) {
            throw new ConflictException(message);
        }
    }

    private LoanRequest lockLoan(Long loanId) {
        return loanRepository.findByIdForUpdate(loanId)
                .orElseThrow(() -> new NotFoundException("Pengajuan tidak ditemukan"));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String normalizeNote(String note) {
        return note == null || note.isBlank() ? null : note.trim();
    }
}
