package com.assetloan.asset.dto;

import com.assetloan.loan.LoanRequest;
import com.assetloan.loan.LoanStatus;
import java.time.LocalDate;

/** Rentang tanggal yang sudah terpakai. Sengaja tanpa identitas peminjam. */
public record BookingRange(LocalDate borrowDate, LocalDate returnDate, LoanStatus status) {

    public static BookingRange from(LoanRequest loan) {
        return new BookingRange(loan.getBorrowDate(), loan.getReturnDate(), loan.getStatus());
    }
}
