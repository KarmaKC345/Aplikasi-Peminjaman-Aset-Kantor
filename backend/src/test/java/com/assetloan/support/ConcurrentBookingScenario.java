package com.assetloan.support;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.asset.AssetStatus;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.loan.LoanRequestRepository;
import com.assetloan.loan.LoanService;
import com.assetloan.loan.dto.CreateLoanRequest;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Banyak karyawan mengajukan aset dan rentang tanggal yang sama pada saat yang persis bersamaan.
 * Dipakai oleh test H2 maupun MySQL, agar perilaku penguncian terbukti di kedua database.
 */
public final class ConcurrentBookingScenario {

    public record Outcome(long succeeded, long storedLoans) {
    }

    private final LoanService loanService;
    private final AssetRepository assetRepository;
    private final LoanRequestRepository loanRepository;
    private final UserRepository userRepository;
    private Long assetId;

    public ConcurrentBookingScenario(LoanService loanService, AssetRepository assetRepository,
                                     LoanRequestRepository loanRepository, UserRepository userRepository) {
        this.loanService = loanService;
        this.assetRepository = assetRepository;
        this.loanRepository = loanRepository;
        this.userRepository = userRepository;
    }

    public Outcome run(int threads, String assetCode) throws Exception {
        assetId = assetRepository.save(new Asset(assetCode, "Proyektor Race", "Proyektor",
                AssetStatus.AVAILABLE, LocalDateTime.now())).getId();
        User budi = userRepository.findByUsername("budi").orElseThrow();
        User siti = userRepository.findByUsername("siti").orElseThrow();
        LocalDate borrow = LocalDate.now(ZoneId.of("Asia/Jakarta")).plusDays(90);
        CreateLoanRequest request = new CreateLoanRequest(assetId, borrow, borrow.plusDays(2), "Rapat umum tahunan");

        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            User borrower = i % 2 == 0 ? budi : siti;
            Callable<Boolean> attempt = () -> {
                startGate.await();
                try {
                    loanService.submit(borrower, request);
                    return true;
                } catch (ConflictException expected) {
                    return false;
                }
            };
            results.add(pool.submit(attempt));
        }
        startGate.countDown();
        pool.shutdown();
        if (!pool.awaitTermination(60, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Pengajuan serentak tidak selesai dalam 60 detik");
        }

        long succeeded = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                succeeded++;
            }
        }
        long stored = loanRepository.findAll().stream().filter(l -> l.getAsset().getId().equals(assetId)).count();
        return new Outcome(succeeded, stored);
    }

    /** Membersihkan data yang dibuat skenario; test ini tidak bisa memakai rollback karena tiap thread commit. */
    public void cleanUp() {
        if (assetId == null) {
            return;
        }
        loanRepository.deleteAll(loanRepository.findAll().stream()
                .filter(l -> l.getAsset().getId().equals(assetId))
                .toList());
        assetRepository.deleteById(assetId);
    }
}
