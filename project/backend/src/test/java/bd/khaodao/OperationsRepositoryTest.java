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
}
