package com.assetloan.loan;

import java.util.List;

public enum LoanStatus {
    PENDING("Menunggu"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
    RETURNED("Dikembalikan"),
    CANCELLED("Dibatalkan");

    /** Status yang "memegang" rentang tanggal aset dan memblokir pengajuan lain yang bentrok. */
    public static final List<LoanStatus> BLOCKING = List.of(PENDING, APPROVED);

    private final String label;

    LoanStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
