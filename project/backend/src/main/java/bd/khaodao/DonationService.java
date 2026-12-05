package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.lock;
import static bd.khaodao.RescueSupport.number;
import static bd.khaodao.RescueSupport.role;
import static bd.khaodao.RescueSupport.str;
import static bd.khaodao.RescueSupport.user;
import static bd.khaodao.RescueSupport.verified;

@Service
class DonationService {
    private final DonationRepository donations;
    private final JdbcTemplate db;

    DonationService(DonationRepository donations, JdbcTemplate db) {
        this.donations = donations;
        this.db = db;
    }

    public List<Map<String, Object>> donations(String actor, boolean mine) {
        return donations.listActive().stream()
                .filter(row -> mine ? str(row, "donor").equals(actor)
                        : DonationStock.from(row).available(System.currentTimeMillis()))
                .map(this::view)
                .toList();
    }

    private Map<String, Object> view(Map<String, Object> row) {
        String donorName = str(user(db, str(row, "donor")), "name");
        return DonationView.from(row, donorName, System.currentTimeMillis());
    }

    @Transactional
    public Map<String, Object> donate(String actor, Map<String, Object> body) {
        var donor = user(db, actor);
        role(donor, "DONOR");
        verified(donor);
        lock(db);
        var donation = DonationInput.parse(body);
        long expiresAt = System.currentTimeMillis() + (long) (donation.expiryHours() * 3_600_000);
        return view(donations.create(actor, donation, expiresAt));
    }

    @Transactional
    public Map<String, Object> edit(String actor, long donationId, Map<String, Object> body, boolean delete) {
        role(user(db, actor), "DONOR");
        lock(db);
        var donation = donations.findActive(donationId);
        if (!str(donation, "donor").equals(actor)) {
            throw fail(403, "This donation belongs to another donor.");
        }
        if (delete) {
            donations.softDelete(donationId);
        } else {
            double quantity = number(body, "quantity", 0, 1_000_000);
            donations.changeQuantity(donationId, DonationStock.from(donation).quantity(), quantity);
        }
        return Map.of("ok", true);
    }
}
