-- Karyawan boleh membatalkan pengajuannya sendiri selama masih menunggu.
ALTER TABLE loan_requests ADD COLUMN cancelled_at DATETIME(6) NULL;

ALTER TABLE loan_requests DROP CONSTRAINT chk_loan_status;
ALTER TABLE loan_requests ADD CONSTRAINT chk_loan_status
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'RETURNED', 'CANCELLED'));

-- Mendukung hitungan dan filter peminjaman terlambat (APPROVED dengan return_date lewat).
CREATE INDEX idx_loan_status_return ON loan_requests (status, return_date);
