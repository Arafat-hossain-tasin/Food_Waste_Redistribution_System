package bd.khaodao;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.number;
import static bd.khaodao.RescueSupport.text;

record DonationInput(String name, String category, double quantity, String unit, String location,
                     double lat, double lng, double expiryHours, boolean coversDelivery) {
    static DonationInput parse(Map<String, Object> body) {
        double quantity = number(body, "quantity", 0.001, 1_000_000);
        double expiryHours = number(body, "expiryHours", 0.01, 168);
        String unit = text(body, "unit", 20, true);
        if (!List.of("kg", "packets", "plates", "pieces", "litres").contains(unit)) {
            throw fail(400, "Invalid unit.");
        }
        return new DonationInput(
                text(body, "name", 160, true),
                text(body, "category", 60, true).toLowerCase(Locale.ROOT),
                quantity,
                unit,
                text(body, "location", 500, true),
                number(body, "lat", -90, 90),
                number(body, "lng", -180, 180),
                expiryHours,
                Boolean.TRUE.equals(body.get("coversDelivery")));
    }
}
