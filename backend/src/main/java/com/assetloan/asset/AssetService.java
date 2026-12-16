package com.assetloan.asset;

import com.assetloan.asset.dto.AssetRequest;
import com.assetloan.asset.dto.AssetResponse;
import com.assetloan.asset.dto.BookingRange;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.common.exception.NotFoundException;
import com.assetloan.loan.LoanRequestRepository;
import com.assetloan.loan.LoanStatus;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final LoanRequestRepository loanRepository;
    private final Clock clock;

    public AssetService(AssetRepository assetRepository, LoanRequestRepository loanRepository, Clock clock) {
        this.assetRepository = assetRepository;
        this.loanRepository = loanRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> listAll() {
        return toResponses(assetRepository.findAllByOrderByNameAsc());
    }

    /** Aset yang boleh diajukan. Aset yang sedang dipinjam tetap tampil: masih bisa diajukan di tanggal lain. */
    @Transactional(readOnly = true)
    public List<AssetResponse> listAvailable() {
        return toResponses(assetRepository.findByStatusOrderByNameAsc(AssetStatus.AVAILABLE));
    }

    @Transactional(readOnly = true)
    public List<BookingRange> upcomingBookings(Long assetId) {
        if (!assetRepository.existsById(assetId)) {
            throw notFound();
        }
        return loanRepository.findUpcomingBookings(assetId, LoanStatus.BLOCKING, LocalDate.now(clock))
                .stream()
                .map(BookingRange::from)
                .toList();
    }

    @Transactional
    public AssetResponse create(AssetRequest request) {
        String code = normalizeCode(request.code());
        if (assetRepository.existsByCodeIgnoreCase(code)) {
            throw duplicateCode(code);
        }
        String category = canonicalCategory(request.category(), assetRepository.findFirstByCategoryIgnoreCase(
                tidy(request.category())));
        Asset asset = new Asset(code, request.name().trim(), category, request.status(), now());
        return AssetResponse.from(assetRepository.save(asset), false);
    }

    @Transactional
    public AssetResponse update(Long id, AssetRequest request) {
        Asset asset = assetRepository.findById(id).orElseThrow(AssetService::notFound);
        String code = normalizeCode(request.code());
        if (assetRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw duplicateCode(code);
        }
        // Aset ini sendiri dikecualikan, agar admin tetap bisa membetulkan ejaan kategori miliknya.
        String category = canonicalCategory(request.category(),
                assetRepository.findFirstByCategoryIgnoreCaseAndIdNot(tidy(request.category()), id));
        asset.update(code, request.name().trim(), category, request.status(), now());
        boolean onLoan = loanRepository.findAssetIdsOnLoan(LoanStatus.APPROVED, LocalDate.now(clock))
                .contains(id);
        return AssetResponse.from(asset, onLoan);
    }

    @Transactional
    public void delete(Long id) {
        Asset asset = assetRepository.findById(id).orElseThrow(AssetService::notFound);
        if (loanRepository.existsByAssetId(id)) {
            throw new ConflictException("Aset memiliki riwayat peminjaman sehingga tidak dapat dihapus. "
                    + "Ubah statusnya menjadi Tidak Tersedia.");
        }
        assetRepository.delete(asset);
    }

    private List<AssetResponse> toResponses(List<Asset> assets) {
        Set<Long> onLoan = loanRepository.findAssetIdsOnLoan(LoanStatus.APPROVED, LocalDate.now(clock));
        return assets.stream()
                .map(a -> AssetResponse.from(a, onLoan.contains(a.getId())))
                .toList();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /**
     * Ejaan kategori yang disimpan. Bila kategori yang sama sudah dipakai aset lain (tanpa membedakan
     * huruf besar/kecil), ejaan yang sudah ada dipakai, sehingga "kamera" tidak menjadi kategori kedua di
     * samping "Kamera". Bila kategori baru, spasi dirapikan dan huruf pertamanya dikapitalkan.
     */
    private static String canonicalCategory(String input, Optional<Asset> sameCategory) {
        return sameCategory.map(Asset::getCategory).orElseGet(() -> capitalizeFirst(tidy(input)));
    }

    /** Membuang spasi di tepi dan merapatkan spasi berulang di tengah. */
    private static String tidy(String text) {
        return text.trim().replaceAll("\\s+", " ");
    }

    private static String capitalizeFirst(String text) {
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Aset tidak ditemukan");
    }

    private static ConflictException duplicateCode(String code) {
        return new ConflictException("Kode aset " + code + " sudah digunakan");
    }
}
