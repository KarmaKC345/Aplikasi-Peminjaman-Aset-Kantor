package com.assetloan.asset;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    List<Asset> findAllByOrderByNameAsc();

    List<Asset> findByStatusOrderByNameAsc(AssetStatus status);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    /** Aset lain yang kategorinya sama tanpa membedakan huruf besar/kecil; dipakai untuk menyeragamkan ejaan. */
    Optional<Asset> findFirstByCategoryIgnoreCase(String category);

    Optional<Asset> findFirstByCategoryIgnoreCaseAndIdNot(String category, Long id);

    /**
     * Mengambil aset sambil mengunci barisnya ({@code SELECT ... FOR UPDATE}) sampai transaksi selesai.
     * Dipakai saat mengajukan dan menyetujui peminjaman agar dua request bersamaan untuk aset yang
     * sama diproses berurutan, sehingga pengecekan bentrok tanggal tidak bisa diloloskan keduanya.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Asset a where a.id = :id")
    Optional<Asset> findByIdForUpdate(@Param("id") Long id);
}
