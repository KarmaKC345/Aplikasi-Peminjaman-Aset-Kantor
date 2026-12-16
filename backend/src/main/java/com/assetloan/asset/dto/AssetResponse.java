package com.assetloan.asset.dto;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetStatus;
import java.time.LocalDateTime;

/**
 * @param onLoan {@code true} bila aset sedang berada di tangan peminjam (disetujui, tanggal pinjam
 *               sudah tiba, belum dikembalikan). Diturunkan dari data peminjaman, bukan disimpan.
 */
public record AssetResponse(Long id, String code, String name, String category, AssetStatus status,
                            boolean onLoan, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static AssetResponse from(Asset asset, boolean onLoan) {
        return new AssetResponse(asset.getId(), asset.getCode(), asset.getName(), asset.getCategory(),
                asset.getStatus(), onLoan, asset.getCreatedAt(), asset.getUpdatedAt());
    }
}
