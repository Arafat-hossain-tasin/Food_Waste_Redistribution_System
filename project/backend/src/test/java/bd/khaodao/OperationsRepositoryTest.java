package bd.khaodao;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest(properties = "spring.datasource.url=jdbc:h2:mem:operations-stage-tests;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OperationsRepositoryTest {
    @Autowired JdbcTemplate db;

    void account(String username, String role, boolean verified, boolean rejected) {
        db.update("INSERT INTO app_users(username,password_hash,name,role,phone,verified,rejected) VALUES (?,?,?,?,?,?,?)",
            username, "unused", username, role, "", verified, rejected);
    }

    void request(long id, String receiver, String status, double quantity) {
        db.update("INSERT INTO food_requests(id,receiver,category,quantity,status,mode) VALUES (?,?,'rice',?,?,'PICKUP')",
            id, receiver, quantity, status);
    }

    @Test void pendingIncludesOnlyApprovedReceiversInRequestOrder() {
        account("approved", "NGO", true, false);
        account("unverified", "NGO", false, false);
        account("rejected", "NGO", true, true);
        request(6, "approved", "PENDING", 3);
        request(2, "approved", "PENDING", 2);
        request(3, "rejected", "PENDING", 1);
        request(4, "unverified", "PENDING", 1);
        request(5, "approved", "COMPLETED", 1);

        assertEquals(java.util.List.of(new PendingFoodRequest(2, "rice", 2), new PendingFoodRequest(6, "rice", 3)),
            new MatchingRepository(db).pending());
    }

    void donation(long id, double stock, double total, long expiry, boolean deleted) {
        db.update("""
            INSERT INTO donations(id,donor,name,category,quantity,total_qty,unit,location,lat,lng,expiry_at,covers_delivery,deleted)
            VALUES (?,'donor','Rice','rice',?,?,'kg','Dhaka',23.78,90.40,?,FALSE,?)
            """, id, stock, total, expiry, deleted);
    }

    @Test void reportSeparatesHistoricalAndAvailableStock() {
        account("admin", "ADMIN", true, false);
        account("donor", "DONOR", true, false);
        account("receiver", "NGO", false, false);
        account("rejected", "NGO", false, true);
        donation(1, 3, 7, Long.MAX_VALUE, false);
        donation(2, 4, 4, 0, false);
        donation(3, 5, 5, Long.MAX_VALUE, true);
        request(1, "receiver", "PENDING", 1);
        request(2, "receiver", "ON_THE_WAY", 1);
        request(3, "receiver", "COMPLETED", 1);
        request(4, "receiver", "CANCELLED", 1);

        var report = new ReportingService(new ReportingRepository(db), db).report("admin");
        assertEquals(java.util.Map.of("donations", 2L, "requests", 4L, "users", 4L,
            "unverified", 1L, "allocated", 2L, "totalQty", 11.0, "remainingQty", 3.0), report);
    }

    MatchingService matching() {
        return new MatchingService(new MatchingRepository(db), new DonationRepository(db), db);
    }

    @Test void operationsRejectNonAdministrators() {
        account("donor", "DONOR", true, false);
        var reporting = new ReportingService(new ReportingRepository(db), db);
        var reportError = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> reporting.report("donor"));
        var matchError = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> matching().matchAsAdmin("donor"));
        assertEquals(403, reportError.getStatusCode().value());
        assertEquals(403, matchError.getStatusCode().value());
    }

    @Test void matchUsesEarliestEligibleDonationAndUpdatesInventory() {
        account("donor", "DONOR", true, false);
        account("receiver", "NGO", true, false);
        long now = System.currentTimeMillis();
        donation(1, 5, 5, now + 200_000, false);
        donation(2, 5, 5, now + 100_000, false);
        donation(3, 9, 9, now + 80_000, true);
        donation(4, 9, 9, now - 80_000, false);
        request(1, "receiver", "PENDING", 3);

        assertEquals(1, matching().match());
        assertEquals(2L, db.queryForObject("SELECT donation_id FROM food_requests WHERE id=1", Long.class));
        assertEquals(2.0, db.queryForObject("SELECT quantity FROM donations WHERE id=2", Double.class));
        assertEquals("ALLOCATED", db.queryForObject("SELECT status FROM food_requests WHERE id=1", String.class));
    }

    @Test void repeatingMatchingDoesNotAllocateTwiceOrOverspend() {
        account("donor", "DONOR", true, false);
        account("receiver", "NGO", true, false);
        donation(1, 5, 5, Long.MAX_VALUE, false);
        request(1, "receiver", "PENDING", 4);
        request(2, "receiver", "PENDING", 2);

        assertEquals(1, matching().match());
        assertEquals(0, matching().match());
        assertEquals(1.0, db.queryForObject("SELECT quantity FROM donations WHERE id=1", Double.class));
        assertEquals("PENDING", db.queryForObject("SELECT status FROM food_requests WHERE id=2", String.class));
    }
}
