package com.assetloan.loan;

import com.assetloan.auth.CurrentUserService;
import com.assetloan.common.ApiResponse;
import com.assetloan.common.PageResponse;
import com.assetloan.loan.dto.ApproveLoanRequest;
import com.assetloan.loan.dto.CreateLoanRequest;
import com.assetloan.loan.dto.LoanResponse;
import com.assetloan.loan.dto.LoanSummary;
import com.assetloan.loan.dto.RejectLoanRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;
    private final CurrentUserService currentUserService;

    public LoanController(LoanService loanService, CurrentUserService currentUserService) {
        this.loanService = loanService;
        this.currentUserService = currentUserService;
    }

    /**
     * Tabel admin. {@code status} menerima nama status atau {@code OVERDUE}; {@code q} mencari di nama
     * peminjam, kode/nama aset, dan keperluan. Ukuran halaman dibatasi 1–50.
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<LoanResponse>> search(
            @RequestParam(defaultValue = "ALL") LoanFilter status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(loanService.search(status, q, page, size));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanSummary> summary() {
        return ApiResponse.ok(loanService.summary());
    }

    /** Riwayat milik user yang login. Kepemilikan ditentukan dari token, bukan dari parameter request. */
    @GetMapping("/my")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<List<LoanResponse>> listMine(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(loanService.listByUser(currentUserService.require(jwt)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<LoanResponse> submit(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody CreateLoanRequest request) {
        return ApiResponse.ok(loanService.submit(currentUserService.require(jwt), request),
                "Pengajuan berhasil dikirim");
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanResponse> approve(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody(required = false) ApproveLoanRequest request) {
        String note = request == null ? null : request.note();
        return ApiResponse.ok(loanService.approve(id, currentUserService.require(jwt), note),
                "Pengajuan disetujui");
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanResponse> reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody RejectLoanRequest request) {
        return ApiResponse.ok(loanService.reject(id, currentUserService.require(jwt), request.note()),
                "Pengajuan ditolak");
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('USER')")
    public ApiResponse<LoanResponse> cancel(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(loanService.cancel(id, currentUserService.require(jwt)), "Pengajuan dibatalkan");
    }

    @PatchMapping("/{id}/return")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LoanResponse> markReturned(@PathVariable Long id) {
        return ApiResponse.ok(loanService.markReturned(id), "Aset ditandai sudah dikembalikan");
    }
}
