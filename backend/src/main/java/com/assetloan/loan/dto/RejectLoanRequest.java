package com.assetloan.loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Penolakan wajib disertai alasan, agar peminjam tahu kenapa pengajuannya ditolak. */
public record RejectLoanRequest(
        @NotBlank(message = "Catatan alasan penolakan wajib diisi")
        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String note) {
}
