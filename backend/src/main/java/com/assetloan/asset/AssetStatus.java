package com.assetloan.asset;

/**
 * Ketersediaan aset yang diatur admin.
 *
 * <p>Status "sedang dipinjam" sengaja tidak disimpan di sini: nilainya diturunkan dari
 * peminjaman yang disetujui, agar tidak ada dua sumber kebenaran yang bisa tidak sinkron.
 */
public enum AssetStatus {
    /** Boleh diajukan untuk dipinjam. */
    AVAILABLE,
    /** Tidak boleh diajukan, misalnya rusak atau sedang diperbaiki. */
    UNAVAILABLE
}
