package com.assetloan.loan;

/** Filter tabel pengajuan admin. {@link #OVERDUE} bukan status tersimpan, melainkan turunan. */
public enum LoanFilter {
    ALL,
    PENDING,
    APPROVED,
    REJECTED,
    RETURNED,
    CANCELLED,
    /** Disetujui, tetapi tanggal kembalinya sudah lewat dan aset belum dikembalikan. */
    OVERDUE
}
