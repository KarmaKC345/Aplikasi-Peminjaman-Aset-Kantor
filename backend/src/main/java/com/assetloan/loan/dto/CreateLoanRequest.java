package com.assetloan.loan.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateLoanRequest(
        @NotNull(message = "Aset wajib dipilih")
        @Positive(message = "Aset tidak valid")
        Long assetId,

        @NotNull(message = "Tanggal pinjam wajib diisi")
        LocalDate borrowDate,

        @NotNull(message = "Tanggal kembali wajib diisi")
        LocalDate returnDate,

        @NotBlank(message = "Keperluan wajib diisi")
        @Size(min = 5, max = 255, message = "Keperluan harus 5 sampai 255 karakter")
        String purpose) {

    /** Validasi lintas-field. Dicek ulang di service, karena service adalah otoritas aturan bisnis. */
    @JsonIgnore
    @AssertTrue(message = "Tanggal kembali tidak boleh lebih awal dari tanggal pinjam")
    public boolean isReturnDateNotBeforeBorrowDate() {
        return borrowDate == null || returnDate == null || !returnDate.isBefore(borrowDate);
    }
}
