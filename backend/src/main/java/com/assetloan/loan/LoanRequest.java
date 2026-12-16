package com.assetloan.loan;

import com.assetloan.asset.Asset;
import com.assetloan.common.exception.ConflictException;
import com.assetloan.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Pengajuan peminjaman aset.
 *
 * <p>Perpindahan status hanya lewat method domain di kelas ini, sehingga state machine
 * {@code PENDING -> APPROVED -> RETURNED} dan {@code PENDING -> REJECTED} tidak bisa dilanggar
 * dari layer mana pun.
 */
@Entity
@Table(name = "loan_requests")
public class LoanRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Column(name = "borrow_date", nullable = false)
    private LocalDate borrowDate;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Column(nullable = false, length = 255)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    @Column(name = "admin_note", length = 255)
    private String adminNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected LoanRequest() {
        // untuk JPA
    }

    private LoanRequest(User user, Asset asset, LocalDate borrowDate, LocalDate returnDate,
                        String purpose, LocalDateTime now) {
        this.user = user;
        this.asset = asset;
        this.borrowDate = borrowDate;
        this.returnDate = returnDate;
        this.purpose = purpose;
        this.status = LoanStatus.PENDING;
        this.createdAt = now;
    }

    public static LoanRequest submit(User user, Asset asset, LocalDate borrowDate, LocalDate returnDate,
                                     String purpose, LocalDateTime now) {
        return new LoanRequest(user, asset, borrowDate, returnDate, purpose, now);
    }

    /** Dipanggil service sebelum pengecekan lain, agar transisi ilegal selalu mendapat pesan status yang tepat. */
    void ensureCanBeApproved() {
        requireStatus(LoanStatus.PENDING, "disetujui");
    }

    public void approve(User admin, String note, LocalDateTime now) {
        ensureCanBeApproved();
        decide(LoanStatus.APPROVED, admin, note, now);
    }

    public void reject(User admin, String note, LocalDateTime now) {
        requireStatus(LoanStatus.PENDING, "ditolak");
        decide(LoanStatus.REJECTED, admin, note, now);
    }

    public void markReturned(LocalDateTime now) {
        requireStatus(LoanStatus.APPROVED, "ditandai dikembalikan");
        this.status = LoanStatus.RETURNED;
        this.returnedAt = now;
    }

    /** Dibatalkan oleh peminjamnya sendiri; hanya selama belum diputuskan admin. */
    public void cancel(LocalDateTime now) {
        requireStatus(LoanStatus.PENDING, "dibatalkan");
        this.status = LoanStatus.CANCELLED;
        this.cancelledAt = now;
    }

    public boolean isOwnedBy(User candidate) {
        return user.getId().equals(candidate.getId());
    }

    /** Disetujui, tetapi tanggal kembalinya sudah lewat dan aset belum dikembalikan. */
    public boolean isOverdueOn(LocalDate today) {
        return status == LoanStatus.APPROVED && returnDate.isBefore(today);
    }

    private void decide(LoanStatus newStatus, User admin, String note, LocalDateTime now) {
        this.status = newStatus;
        this.decidedBy = admin;
        this.adminNote = note;
        this.decidedAt = now;
    }

    private void requireStatus(LoanStatus expected, String action) {
        if (status != expected) {
            throw new ConflictException(
                    "Pengajuan berstatus " + status.getLabel() + " tidak dapat " + action);
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Asset getAsset() {
        return asset;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public String getPurpose() {
        return purpose;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public User getDecidedBy() {
        return decidedBy;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
