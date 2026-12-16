package com.assetloan.loan;

import static org.assertj.core.api.Assertions.assertThat;

import com.assetloan.asset.AssetRepository;
import com.assetloan.support.ConcurrentBookingScenario;
import com.assetloan.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Banyak pengajuan serentak untuk aset dan rentang yang sama: tepat satu boleh lolos.
 * Tanpa penguncian baris aset, semua thread bisa melewati pengecekan bentrok sebelum ada yang menyimpan.
 * Versi MySQL sungguhan ada di {@code MySqlIntegrationTest}.
 */
@SpringBootTest
class LoanConcurrencyTest {

    @Autowired
    private LoanService loanService;
    @Autowired
    private AssetRepository assetRepository;
    @Autowired
    private LoanRequestRepository loanRepository;
    @Autowired
    private UserRepository userRepository;

    private ConcurrentBookingScenario scenario;

    @BeforeEach
    void setUp() {
        scenario = new ConcurrentBookingScenario(loanService, assetRepository, loanRepository, userRepository);
    }

    @AfterEach
    void cleanUp() {
        scenario.cleanUp();
    }

    @Test
    void onlyOneOfManySimultaneousRequestsForTheSameRangeSucceeds() throws Exception {
        ConcurrentBookingScenario.Outcome outcome = scenario.run(8, "RACE-001");

        assertThat(outcome.succeeded()).isEqualTo(1);
        assertThat(outcome.storedLoans()).isEqualTo(1);
    }
}
