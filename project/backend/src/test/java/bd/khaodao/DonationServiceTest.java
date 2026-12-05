package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest(properties = "spring.datasource.url=jdbc:h2:mem:donation-service;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({DonationRepository.class, DonationService.class})
class DonationServiceTest {
    @Autowired JdbcTemplate db;
    @Autowired DonationRepository repository;
    @Autowired DonationService service;

    @BeforeEach
    void setUp() {
        insertUser("owner", "DONOR", true);
        insertUser("other", "DONOR", true);
        insertUser("pending", "DONOR", false);
        insertUser("receiver", "NGO", true);
    }

    @Test
    void ownerListingAndStockUpdatesPreserveReservations() {
        var created = service.donate("owner", donation());
        long id = ((Number) created.get("id")).longValue();
        assertEquals("owner", created.get("donorName"));
        assertEquals(List.of(created), service.donations("receiver", false));
        assertEquals(List.of(), service.donations("other", true));

        repository.reserve(repository.find(id), 2.0);
        assertEquals(Map.of("ok", true), service.edit("owner", id, Map.of("quantity", 0.0), false));
        var remaining = service.donations("owner", true).getFirst();
        assertEquals(2.0, remaining.get("originalQty"));
        assertEquals("ALLOCATED", remaining.get("status"));
        assertEquals(List.of(), service.donations("receiver", false));

        assertEquals(Map.of("ok", true), service.edit("owner", id, Map.of(), true));
        assertEquals(List.of(), service.donations("owner", true));
        assertEquals(true, repository.find(id).get("deleted"));
    }

    @Test
    void enforcesRoleApprovalAndOwnershipForWrites() {
        assertStatus(403, () -> service.donate("pending", donation()));
        assertStatus(403, () -> service.donate("receiver", donation()));
        long id = ((Number) service.donate("owner", donation()).get("id")).longValue();
        assertStatus(403, () -> service.edit("other", id, Map.of("quantity", 1), false));
        assertStatus(403, () -> service.edit("other", id, Map.of(), true));
        assertStatus(404, () -> service.edit("owner", -1, Map.of("quantity", 1), false));
    }

    private void insertUser(String username, String role, boolean verified) {
        db.update("""
                INSERT INTO app_users(username, password_hash, name, role, phone, verified)
                VALUES (?, 'test-hash', ?, ?, '', ?)
                """, username, username, role, verified);
    }

    private Map<String, Object> donation() {
        return Map.of("name", "Rice", "category", "rice", "quantity", 5, "unit", "kg",
                "location", "Dhaka", "lat", 23.78, "lng", 90.4, "expiryHours", 24);
    }

    private void assertStatus(int status, Runnable write) {
        var error = assertThrows(ResponseStatusException.class, write::run);
        assertEquals(status, error.getStatusCode().value());
    }
}
