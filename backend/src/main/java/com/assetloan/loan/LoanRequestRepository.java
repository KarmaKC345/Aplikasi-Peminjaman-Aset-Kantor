package com.assetloan.loan;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanRequestRepository extends JpaRepository<LoanRequest, Long> {

    /**
     * Ada pengajuan lain pada aset yang sama, berstatus salah satu {@code statuses}, yang rentang
     * tanggalnya beririsan dengan [borrowDate, returnDate]? Kedua ujung rentang inklusif.
     *
     * @param excludeId id pengajuan yang dikecualikan (saat menyetujui pengajuan itu sendiri), boleh null
     */
    @Query("""
            select count(l) > 0 from LoanRequest l
            where l.asset.id = :assetId
              and l.status in :statuses
              and l.borrowDate <= :returnDate
              and l.returnDate >= :borrowDate
              and (:excludeId is null or l.id <> :excludeId)
            """)
    boolean existsOverlap(@Param("assetId") Long assetId,
                          @Param("borrowDate") LocalDate borrowDate,
                          @Param("returnDate") LocalDate returnDate,
                          @Param("statuses") Collection<LoanStatus> statuses,
                          @Param("excludeId") Long excludeId);

    /**
     * Pencarian berhalaman untuk tabel admin. Parameter null berarti tidak memfilter.
     * {@code pattern} sudah berbentuk {@code %kata%} dalam huruf kecil.
     */
    @EntityGraph(attributePaths = {"user", "asset", "decidedBy"})
    @Query(value = """
            select l from LoanRequest l
            where (:status is null or l.status = :status)
              and (:returnBefore is null or l.returnDate < :returnBefore)
              and (:pattern is null
                   or lower(l.user.fullName) like :pattern or lower(l.user.username) like :pattern
                   or lower(l.asset.code) like :pattern or lower(l.asset.name) like :pattern
                   or lower(l.purpose) like :pattern)
            """,
            countQuery = """
            select count(l) from LoanRequest l
            where (:status is null or l.status = :status)
              and (:returnBefore is null or l.returnDate < :returnBefore)
              and (:pattern is null
                   or lower(l.user.fullName) like :pattern or lower(l.user.username) like :pattern
                   or lower(l.asset.code) like :pattern or lower(l.asset.name) like :pattern
                   or lower(l.purpose) like :pattern)
            """)
    Page<LoanRequest> search(@Param("status") LoanStatus status,
                             @Param("returnBefore") LocalDate returnBefore,
                             @Param("pattern") String pattern,
                             Pageable pageable);

    @Query("select l.status, count(l) from LoanRequest l group by l.status")
    List<Object[]> countPerStatus();

    long countByStatusAndReturnDateBefore(LoanStatus status, LocalDate date);

    @Query("""
            select l from LoanRequest l
            join fetch l.user join fetch l.asset left join fetch l.decidedBy
            where l.user.id = :userId
            order by l.createdAt desc, l.id desc
            """)
    List<LoanRequest> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
            select l from LoanRequest l
            join fetch l.user join fetch l.asset left join fetch l.decidedBy
            where l.id = :id
            """)
    Optional<LoanRequest> findByIdWithDetails(@Param("id") Long id);

    /** Id aset yang sedang berada di tangan peminjam: disetujui, tanggal pinjam sudah tiba, belum kembali. */
    @Query("""
            select distinct l.asset.id from LoanRequest l
            where l.status = :status and l.borrowDate <= :today
            """)
    Set<Long> findAssetIdsOnLoan(@Param("status") LoanStatus status, @Param("today") LocalDate today);

    /** Rentang tanggal yang sudah terpakai pada sebuah aset, dari hari ini ke depan. */
    @Query("""
            select l from LoanRequest l
            where l.asset.id = :assetId
              and l.status in :statuses
              and l.returnDate >= :today
            order by l.borrowDate asc
            """)
    List<LoanRequest> findUpcomingBookings(@Param("assetId") Long assetId,
                                           @Param("statuses") Collection<LoanStatus> statuses,
                                           @Param("today") LocalDate today);

    /** Mengunci baris pengajuan sampai transaksi selesai, agar dua admin tidak memutuskan pengajuan yang sama bersamaan. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoanRequest l where l.id = :id")
    Optional<LoanRequest> findByIdForUpdate(@Param("id") Long id);

    boolean existsByAssetId(Long assetId);
}
