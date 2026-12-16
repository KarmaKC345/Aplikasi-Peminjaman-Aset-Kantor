package com.assetloan.loan.dto;

/** Jumlah pengajuan per status, untuk penanda di tab filter admin. */
public record LoanSummary(long all, long pending, long approved, long rejected, long returned,
                          long cancelled, long overdue) {
}
