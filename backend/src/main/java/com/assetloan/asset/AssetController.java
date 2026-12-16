package com.assetloan.asset;

import com.assetloan.asset.dto.AssetRequest;
import com.assetloan.asset.dto.AssetResponse;
import com.assetloan.asset.dto.BookingRange;
import com.assetloan.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<AssetResponse>> listAll() {
        return ApiResponse.ok(assetService.listAll());
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ApiResponse<List<AssetResponse>> listAvailable() {
        return ApiResponse.ok(assetService.listAvailable());
    }

    @GetMapping("/{id}/bookings")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ApiResponse<List<BookingRange>> bookings(@PathVariable Long id) {
        return ApiResponse.ok(assetService.upcomingBookings(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
        return ApiResponse.ok(assetService.create(request), "Aset berhasil ditambahkan");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AssetResponse> update(@PathVariable Long id, @Valid @RequestBody AssetRequest request) {
        return ApiResponse.ok(assetService.update(id, request), "Aset berhasil diperbarui");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        assetService.delete(id);
        return ApiResponse.ok(null, "Aset berhasil dihapus");
    }
}
