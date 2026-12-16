package com.assetloan.asset.dto;

import com.assetloan.asset.AssetStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AssetRequest(
        @NotBlank(message = "Kode aset wajib diisi")
        @Size(max = 50, message = "Kode aset maksimal 50 karakter")
        @Pattern(regexp = "^\\s*[A-Za-z0-9-]+\\s*$",
                message = "Kode aset hanya boleh berisi huruf, angka, dan tanda hubung (-)")
        String code,

        @NotBlank(message = "Nama aset wajib diisi")
        @Size(max = 100, message = "Nama aset maksimal 100 karakter")
        String name,

        @NotBlank(message = "Kategori wajib diisi")
        @Size(max = 50, message = "Kategori maksimal 50 karakter")
        String category,

        @NotNull(message = "Status ketersediaan wajib dipilih")
        AssetStatus status) {
}
