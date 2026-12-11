package bd.khaodao;

import java.util.Map;

record DonationStock(double quantity, long expiryAt) {
    private static final long URGENCY_THRESHOLD_MILLIS = 7_200_000L;

    static DonationStock from(Map<String, Object> row) {
        return new DonationStock(((Number) row.get("quantity")).doubleValue(),
                ((Number) row.get("expiry_at")).longValue());
    }

    boolean expired(long now) {
        return expiryAt <= now;
    }

    boolean available(long now) {
        return quantity > 0 && !expired(now);
    }

    String status(long now) {
        if (expired(now)) {
            return "EXPIRED";
        }
        return quantity <= 0 ? "ALLOCATED" : "AVAILABLE";
    }

    String urgency(long now) {
        return expiryAt - now < URGENCY_THRESHOLD_MILLIS ? "HIGH" : "NORMAL";
    }
}
