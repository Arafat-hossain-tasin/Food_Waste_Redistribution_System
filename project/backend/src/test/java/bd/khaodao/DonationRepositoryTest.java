package bd.khaodao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest(properties = "spring.datasource.url=jdbc:h2:mem:donation-repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(DonationRepository.class)
class DonationRepositoryTest {
    @Autowired JdbcTemplate db;
    @Autowired DonationRepository donations;

    @BeforeEach
    void createDonor() {
        db.update("""
                INSERT INTO app_users(username, password_hash, name, role, phone, verified)
                VALUES ('cafeteria', 'test-hash', 'Cafeteria', 'DONOR', '', TRUE)
                """);
    }

    @Test
    void choosesTheEarliestAvailableStockAndBreaksTiesById() {
        long now = System.currentTimeMillis();
        add("later", "rice", 5, now + 180_000);
        add("too-small", "rice", 1, now + 60_000);
        add("expired", "rice", 5, now - 1);
        long deleted = add("deleted", "rice", 5, now + 60_000);
        donations.softDelete(deleted);
        long earliest = add("first", "rice", 5, now + 120_000);
        add("tie", "rice", 5, now + 120_000);
        add("other-category", "bread", 5, now + 60_000);

        var candidate = donations.earliestAvailable("rice", 2.0, now).orElseThrow();
        assertEquals(earliest, ((Number) candidate.get("id")).longValue());
        assertTrue(donations.earliestAvailable("rice", 6.0, now).isEmpty());
    }

    @Test
    void reservesAndRestoresStockAndRejectsUnavailableDonations() {
        long now = System.currentTimeMillis();
        long donation = add("stock", "rice", 5, now + 180_000);
        donations.reserve(donations.find(donation), 3.0);
        assertEquals(2.0, donations.find(donation).get("quantity"));

        assertConflict(() -> donations.reserve(donations.find(donation), 3.0));
        donations.restore(donation, 3.0);
        assertEquals(5.0, donations.find(donation).get("quantity"));

        long expired = add("expired", "rice", 5, now - 1);
        assertConflict(() -> donations.reserve(donations.find(expired), 1.0));
        donations.softDelete(donation);
        assertConflict(() -> donations.reserve(donations.find(donation), 1.0));
    }

    private long add(String name, String category, double quantity, long expiry) {
        var input = new DonationInput(name, category, quantity, "kg", "Dhaka", 23.78, 90.4, 1.0, false);
        return ((Number) donations.create("cafeteria", input, expiry).get("id")).longValue();
    }

    private void assertConflict(Runnable write) {
        var error = assertThrows(ResponseStatusException.class, write::run);
        assertEquals(409, error.getStatusCode().value());
    }
}
