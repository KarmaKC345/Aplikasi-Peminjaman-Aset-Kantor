package com.assetloan.mysql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.loan.LoanFilter;
import com.assetloan.loan.LoanRequest;
import com.assetloan.loan.LoanRequestRepository;
import com.assetloan.loan.LoanService;
import com.assetloan.support.ConcurrentBookingScenario;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/**
 * Test terhadap MySQL 8.4 sungguhan (Docker), untuk hal yang bisa berbeda dari H2: migrasi Flyway,
 * constraint CHECK, perilaku penguncian baris, dan query pencarian. Dilewati otomatis tanpa Docker.
 * Semua test MySQL sengaja berada di satu kelas agar satu container dipakai bersama.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class MySqlIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private LoanService loanService;
    @Autowired
    private AssetRepository assetRepository;
    @Autowired
    private LoanRequestRepository loanRepository;
    @Autowired
    private UserRepository userRepository;

    @Test
    void allMigrationsApplyToMySql() {
        Integer applied = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success = 1 and version is not null", Integer.class);
        assertThat(applied).isEqualTo(2);
        assertThat(jdbc.queryForObject("select version()", String.class)).startsWith("8.4");
    }

    @Test
    void onlyOneOfManySimultaneousRequestsSucceedsOnMySql() throws Exception {
        ConcurrentBookingScenario scenario =
                new ConcurrentBookingScenario(loanService, assetRepository, loanRepository, userRepository);
        try {
            ConcurrentBookingScenario.Outcome outcome = scenario.run(8, "RACE-MYSQL");

            assertThat(outcome.succeeded()).isEqualTo(1);
            assertThat(outcome.storedLoans()).isEqualTo(1);
        } finally {
            scenario.cleanUp();
        }
    }

    @Test
    void mySqlEnforcesTheCheckConstraints() {
        Long userId = userRepository.findByUsername("budi").orElseThrow().getId();
        Long assetId = assetRepository.findAll().getFirst().getId();
        String insert = """
                insert into loan_requests (user_id, asset_id, borrow_date, return_date, purpose, status, created_at)
                values (?, ?, ?, ?, 'Uji constraint', ?, now())
                """;

        // JdbcTemplate tidak mengenali kode galat 3819 MySQL, jadi yang dicek adalah pesan constraint-nya.
        assertThatThrownBy(() -> jdbc.update(insert, userId, assetId, "2027-01-10", "2027-01-09", "PENDING"))
                .hasMessageContaining("chk_loan_dates");
        assertThatThrownBy(() -> jdbc.update(insert, userId, assetId, "2027-02-01", "2027-02-01", "LOST"))
                .hasMessageContaining("chk_loan_status");
        assertThat(jdbc.update(insert, userId, assetId, "2027-02-01", "2027-02-01", "CANCELLED")).isEqualTo(1);
        jdbc.update("delete from loan_requests where purpose = 'Uji constraint'");
    }

    /**
     * Jalur yang dipakai aplikasi (JPA/Hibernate) harus menerjemahkan pelanggaran CHECK di MySQL menjadi
     * DataIntegrityViolationException, agar GlobalExceptionHandler menjawab 409, bukan 500.
     */
    @Test
    void checkViolationThroughJpaBecomesADataIntegrityViolation() {
        User budi = userRepository.findByUsername("budi").orElseThrow();
        Asset asset = assetRepository.findAll().getFirst();
        LoanRequest reversed = LoanRequest.submit(budi, asset, LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 9),
                "Tanggal terbalik", LocalDateTime.now());

        assertThatThrownBy(() -> loanRepository.saveAndFlush(reversed))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void searchAndSummaryQueriesRunOnMySql() {
        assertThat(loanService.search(LoanFilter.OVERDUE, "budi", 0, 10).totalItems()).isZero();
        assertThat(loanService.search(LoanFilter.ALL, null, 0, 10).page()).isZero();
        assertThat(loanService.summary().all()).isGreaterThanOrEqualTo(0);
    }
}
