package com.assetloan.loan.dto;

import jakarta.validation.constraints.Size;

/** Catatan persetujuan bersifat opsional. */
public record ApproveLoanRequest(
        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String note) {
}
