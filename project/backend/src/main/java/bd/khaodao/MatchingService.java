package bd.khaodao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static bd.khaodao.RescueSupport.id;
import static bd.khaodao.RescueSupport.lock;
import static bd.khaodao.RescueSupport.role;
import static bd.khaodao.RescueSupport.user;

@Service
class MatchingService {
    private final MatchingRepository requests;
    private final DonationRepository donations;
    private final JdbcTemplate db;

    MatchingService(MatchingRepository requests, DonationRepository donations, JdbcTemplate db) {
        this.requests = requests;
        this.donations = donations;
        this.db = db;
    }

    @Transactional
    public int match() {
        lock(db);
        int allocated = 0;
        for (PendingFoodRequest request : requests.pending()) {
            var candidate = donations.earliestAvailable(request.category(), request.quantity(), System.currentTimeMillis());
            if (candidate.isPresent()) {
                var donation = candidate.get();
                donations.reserve(donation, request.quantity());
                requests.allocate(request.id(), id(donation, "id"));
                allocated++;
            }
        }
        return allocated;
    }

    @Transactional
    public int matchAsAdmin(String actor) {
        role(user(db, actor), "ADMIN");
        return match();
    }
}
