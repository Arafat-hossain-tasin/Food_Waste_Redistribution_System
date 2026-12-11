package bd.khaodao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class DonationView {
    private DonationView() {
    }

    static Map<String, Object> from(Map<String, Object> row, String donorName, long now) {
        var view = new LinkedHashMap<String, Object>();
        for (String field : List.of("id", "donor", "name", "category", "quantity", "unit",
                "location", "lat", "lng")) {
            view.put(field, row.get(field));
        }
        var stock = DonationStock.from(row);
        view.put("donorName", donorName);
        view.put("expiryAt", row.get("expiry_at"));
        view.put("coversDelivery", row.get("covers_delivery"));
        view.put("originalQty", row.get("total_qty"));
        view.put("status", stock.status(now));
        view.put("urgency", stock.urgency(now));
        return view;
    }
}
