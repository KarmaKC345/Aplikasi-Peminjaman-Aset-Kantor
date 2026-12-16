package com.assetloan.loan.dto;

import com.assetloan.loan.LoanRequest;
import com.assetloan.loan.LoanStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoanResponse(
        Long id,
        AssetSummary asset,
        BorrowerSummary borrower,
        LocalDate borrowDate,
        LocalDate returnDate,
        String purpose,
        LoanStatus status,
        String statusLabel,
        String adminNote,
        String decidedBy,
        LocalDateTime decidedAt,
        LocalDateTime returnedAt,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt,
        boolean overdue) {

    /** @param today hari ini di zona kantor, untuk menentukan apakah peminjaman terlambat */
    public static LoanResponse from(LoanRequest loan, LocalDate today) {
        return new LoanResponse(
                loan.getId(),
                new AssetSummary(loan.getAsset().getId(), loan.getAsset().getCode(),
                        loan.getAsset().getName(), loan.getAsset().getCategory()),
                new BorrowerSummary(loan.getUser().getId(), loan.getUser().getUsername(),
                        loan.getUser().getFullName()),
                loan.getBorrowDate(),
                loan.getReturnDate(),
                loan.getPurpose(),
                loan.getStatus(),
                loan.getStatus().getLabel(),
                loan.getAdminNote(),
                loan.getDecidedBy() == null ? null : loan.getDecidedBy().getFullName(),
                loan.getDecidedAt(),
                loan.getReturnedAt(),
                loan.getCancelledAt(),
                loan.getCreatedAt(),
                loan.isOverdueOn(today));
    }

    public record AssetSummary(Long id, String code, String name, String category) {
    }

    public record BorrowerSummary(Long id, String username, String fullName) {
    }
}
