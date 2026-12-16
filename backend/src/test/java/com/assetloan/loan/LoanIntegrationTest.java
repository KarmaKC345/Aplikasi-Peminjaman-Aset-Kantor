package com.assetloan.loan;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.assetloan.support.IntegrationTestSupport;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@Transactional // setiap test di-rollback
class LoanIntegrationTest extends IntegrationTestSupport {

    /** CAM-001 dari data seed; dipakai bersama tapi aman karena tiap test di-rollback. */
    private Integer assetId;
    private String admin;
    private String budi;
    private String siti;

    @BeforeEach
    void setUp() throws Exception {
        admin = bearer(adminToken());
        budi = bearer(budiToken());
        siti = bearer(sitiToken());
        String body = mvc.perform(get("/api/assets").header(HttpHeaders.AUTHORIZATION, admin))
                .andReturn().getResponse().getContentAsString();
        assetId = JsonPath.<java.util.List<Integer>>read(body, "$.data[?(@.code == 'CAM-001')].id").get(0);
    }

    private ResultActions submit(String auth, LocalDate borrow, LocalDate ret) throws Exception {
        return mvc.perform(post("/api/loans").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("assetId", assetId, "borrowDate", borrow, "returnDate", ret,
                        "purpose", "Dokumentasi acara kantor")));
    }

    private Integer submitOk(String auth, LocalDate borrow, LocalDate ret) throws Exception {
        String body = submit(auth, borrow, ret).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    private ResultActions approve(Integer loanId, String note) throws Exception {
        return mvc.perform(patch("/api/loans/" + loanId + "/approve").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(json("note", note)));
    }

    @Test
    void fullLifecyclePendingApprovedReturned() throws Exception {
        LocalDate d = today();
        Integer loanId = submitOk(budi, d, d.plusDays(2));

        approve(loanId, "Ambil di ruang IT")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.adminNote").value("Ambil di ruang IT"))
                .andExpect(jsonPath("$.data.decidedBy").value("Administrator"));

        // Tanggal pinjam sudah tiba → aset tampil "sedang dipinjam".
        mvc.perform(get("/api/assets/available").header(HttpHeaders.AUTHORIZATION, budi))
                .andExpect(jsonPath("$.data[?(@.code == 'CAM-001')].onLoan").value(true));

        mvc.perform(patch("/api/loans/" + loanId + "/return").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNED"))
                .andExpect(jsonPath("$.data.statusLabel").value("Dikembalikan"));

        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, budi))
                .andExpect(jsonPath("$.data[0].status").value("RETURNED"));
    }

    @Test
    void overlappingRangeIsRejectedForPendingAndApprovedLoans() throws Exception {
        LocalDate d = today().plusDays(10);
        Integer first = submitOk(budi, d, d.plusDays(4)); // 10..14, masih PENDING

        submit(siti, d.plusDays(2), d.plusDays(6)).andExpect(status().isConflict()); // beririsan di tengah
        submit(siti, d.minusDays(2), d).andExpect(status().isConflict());            // menyentuh hari pertama
        submit(siti, d.plusDays(4), d.plusDays(5)).andExpect(status().isConflict()); // menyentuh hari terakhir
        submit(siti, d.minusDays(1), d.plusDays(8)).andExpect(status().isConflict()); // membungkus seluruhnya

        approve(first, null).andExpect(status().isOk());
        submit(siti, d.plusDays(1), d.plusDays(1)).andExpect(status().isConflict()); // di dalam rentang APPROVED
    }

    @Test
    void adjacentRangesDoNotConflict() throws Exception {
        LocalDate d = today().plusDays(20);
        submitOk(budi, d, d.plusDays(2));
        submitOk(siti, d.plusDays(3), d.plusDays(5));
        submitOk(siti, d.minusDays(3), d.minusDays(1));
    }

    @Test
    void rejectedOrReturnedLoansFreeTheRange() throws Exception {
        LocalDate d = today().plusDays(30);
        Integer loanId = submitOk(budi, d, d.plusDays(1));
        mvc.perform(patch("/api/loans/" + loanId + "/reject").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json("note", "Bentrok audit")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));

        submitOk(siti, d, d.plusDays(1));
    }

    @Test
    void dateValidationIsEnforcedByTheApi() throws Exception {
        LocalDate d = today().plusDays(5);
        submit(budi, d, d.minusDays(1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.returnDateNotBeforeBorrowDate")
                        .value("Tanggal kembali tidak boleh lebih awal dari tanggal pinjam"));
        submit(budi, today().minusDays(1), today())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tanggal pinjam tidak boleh di masa lalu"));
    }

    @Test
    void missingFieldsFailValidation() throws Exception {
        mvc.perform(post("/api/loans").header(HttpHeaders.AUTHORIZATION, budi)
                        .contentType(MediaType.APPLICATION_JSON).content(json("purpose", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.assetId").value("Aset wajib dipilih"))
                .andExpect(jsonPath("$.errors.borrowDate").value("Tanggal pinjam wajib diisi"))
                .andExpect(jsonPath("$.errors.returnDate").value("Tanggal kembali wajib diisi"))
                .andExpect(jsonPath("$.errors.purpose").value("Keperluan harus 5 sampai 255 karakter"));
    }

    @Test
    void purposePaddedWithSpacesIsMeasuredAfterTrimming() throws Exception {
        mvc.perform(post("/api/loans").header(HttpHeaders.AUTHORIZATION, budi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("assetId", assetId, "borrowDate", today(), "returnDate", today(),
                                "purpose", "  a      ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Keperluan harus 5 sampai 255 karakter"));
    }

    @Test
    void unavailableAssetCannotBeRequested() throws Exception {
        String body = mvc.perform(get("/api/assets").header(HttpHeaders.AUTHORIZATION, admin))
                .andReturn().getResponse().getContentAsString();
        Integer unavailable = JsonPath.<java.util.List<Integer>>read(body, "$.data[?(@.code == 'CAM-002')].id").get(0);
        mvc.perform(post("/api/loans").header(HttpHeaders.AUTHORIZATION, budi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("assetId", unavailable, "borrowDate", today(), "returnDate", today(),
                                "purpose", "Dokumentasi")))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectRequiresANote() throws Exception {
        Integer loanId = submitOk(budi, today().plusDays(40), today().plusDays(41));
        mvc.perform(patch("/api/loans/" + loanId + "/reject").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json("note", "   ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.note").value("Catatan alasan penolakan wajib diisi"));
    }

    @Test
    void approveWorksWithoutABody() throws Exception {
        Integer loanId = submitOk(budi, today().plusDays(45), today().plusDays(45));
        mvc.perform(patch("/api/loans/" + loanId + "/approve").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));
    }

    @Test
    void illegalTransitionsAreConflicts() throws Exception {
        Integer loanId = submitOk(budi, today().plusDays(50), today().plusDays(51));
        mvc.perform(patch("/api/loans/" + loanId + "/return").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Pengajuan berstatus Menunggu tidak dapat ditandai dikembalikan"));
        approve(loanId, null).andExpect(status().isOk());
        approve(loanId, null).andExpect(status().isConflict());
    }

    @Test
    void usersOnlySeeTheirOwnHistory() throws Exception {
        submitOk(budi, today().plusDays(60), today().plusDays(61));

        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, budi))
                .andExpect(jsonPath("$.data[*].borrower.username").value(org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("budi"))));
        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, siti))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void bookingsExposeRangesWithoutBorrowerIdentity() throws Exception {
        LocalDate d = today().plusDays(70);
        submitOk(budi, d, d.plusDays(1));
        mvc.perform(get("/api/assets/" + assetId + "/bookings").header(HttpHeaders.AUTHORIZATION, siti))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].borrowDate").value(d.toString()))
                .andExpect(jsonPath("$.data[0].borrower").doesNotExist());
    }

    @Autowired
    private LoanRequestRepository loanRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AssetRepository assetRepository;

    private ResultActions cancel(String auth, Integer loanId) throws Exception {
        return mvc.perform(patch("/api/loans/" + loanId + "/cancel").header(HttpHeaders.AUTHORIZATION, auth));
    }

    @Test
    void borrowerCanCancelAPendingRequestAndFreeTheDates() throws Exception {
        LocalDate d = today().plusDays(90);
        Integer loanId = submitOk(budi, d, d.plusDays(1));

        cancel(budi, loanId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.statusLabel").value("Dibatalkan"))
                .andExpect(jsonPath("$.data.cancelledAt").isNotEmpty());

        submitOk(siti, d, d.plusDays(1));
    }

    @Test
    void cancellingSomeoneElsesRequestLooksLikeItDoesNotExist() throws Exception {
        Integer loanId = submitOk(budi, today().plusDays(92), today().plusDays(92));

        cancel(siti, loanId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pengajuan tidak ditemukan"));
    }

    @Test
    void decidedRequestsCannotBeCancelled() throws Exception {
        Integer loanId = submitOk(budi, today().plusDays(94), today().plusDays(94));
        approve(loanId, null).andExpect(status().isOk());

        cancel(budi, loanId).andExpect(status().isConflict());
    }

    /** Peminjaman lampau tidak bisa dibuat lewat API (tanggal pinjam harus ≥ hari ini), jadi disisipkan langsung. */
    private void insertOverdueLoan() {
        User borrower = userRepository.findByUsername("budi").orElseThrow();
        User adminUser = userRepository.findByUsername("admin").orElseThrow();
        Asset asset = assetRepository.findById(assetId.longValue()).orElseThrow();
        LocalDateTime when = LocalDateTime.now().minusDays(10);
        LoanRequest loan = LoanRequest.submit(borrower, asset, today().minusDays(10), today().minusDays(3),
                "Peminjaman lampau", when);
        loan.approve(adminUser, null, when);
        loanRepository.save(loan);
    }

    @Test
    void overdueLoansAreFlaggedFilteredAndCounted() throws Exception {
        insertOverdueLoan();
        submitOk(budi, today().plusDays(96), today().plusDays(96)); // tidak terlambat

        mvc.perform(get("/api/loans").param("status", "OVERDUE").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.items[0].purpose").value("Peminjaman lampau"))
                .andExpect(jsonPath("$.data.items[0].overdue").value(true));
        mvc.perform(get("/api/loans/summary").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.overdue").value(1))
                .andExpect(jsonPath("$.data.approved").value(1))
                .andExpect(jsonPath("$.data.pending").value(1))
                .andExpect(jsonPath("$.data.all").value(2));
        mvc.perform(get("/api/loans/my").header(HttpHeaders.AUTHORIZATION, budi))
                .andExpect(jsonPath("$.data[?(@.purpose == 'Peminjaman lampau')].overdue").value(true));
    }

    @Test
    void adminListIsSearchableFilterableAndPaged() throws Exception {
        for (int i = 0; i < 3; i++) {
            submitOk(budi, today().plusDays(100 + i * 2), today().plusDays(100 + i * 2));
        }
        Integer sitiLoan = submitOk(siti, today().plusDays(110), today().plusDays(110));
        mvc.perform(patch("/api/loans/" + sitiLoan + "/reject").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content(json("note", "Tidak tersedia")));

        mvc.perform(get("/api/loans").param("size", "2").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.items", hasSize(2)))
                .andExpect(jsonPath("$.data.totalItems").value(4))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.items[0].borrower.username").value("siti")); // terbaru di atas
        mvc.perform(get("/api/loans").param("size", "2").param("page", "1").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.items", hasSize(2)));
        mvc.perform(get("/api/loans").param("q", "SITI R").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.totalItems").value(1));
        mvc.perform(get("/api/loans").param("q", "cam-001").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.totalItems").value(4));
        mvc.perform(get("/api/loans").param("status", "REJECTED").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.totalItems").value(1))
                .andExpect(jsonPath("$.data.items[0].adminNote").value("Tidak tersedia"));
        mvc.perform(get("/api/loans").param("size", "500").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.size").value(50));
        mvc.perform(get("/api/loans").param("status", "BOGUS").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assetWithLoanHistoryCannotBeDeleted() throws Exception {
        submitOk(budi, today().plusDays(80), today().plusDays(80));
        mvc.perform(delete("/api/assets/" + assetId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isConflict());
    }
}
