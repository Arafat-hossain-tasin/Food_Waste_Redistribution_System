package bd.khaodao;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.number;
import static bd.khaodao.RescueSupport.text;

record RequestInput(
    double quantity,
    String mode,
    Long donationId,
    String category,
    Double dropLatitude,
    Double dropLongitude,
    String dropAddress
) {
    static RequestInput read(Map<String, Object> payload) {
        double quantity = number(payload, "quantity", 0.001, 1_000_000);
        String mode = text(payload, "mode", 20, false);
        if (mode.isEmpty()) {
            mode = "PICKUP";
        }
        if (!List.of("PICKUP", "DELIVERY").contains(mode)) {
            throw fail(400, "Invalid collection mode.");
        }

        Double dropLatitude = null;
        Double dropLongitude = null;
        String dropAddress = "";
        if (mode.equals("DELIVERY")) {
            dropLatitude = number(payload, "dropLat", -90, 90);
            dropLongitude = number(payload, "dropLng", -180, 180);
            dropAddress = text(payload, "dropAddress", 500, true);
        }

        Long donationId = null;
        String category = null;
        if (payload.get("donationId") != null) {
            donationId = (long) number(payload, "donationId", 1, Long.MAX_VALUE);
        } else {
            if (mode.equals("DELIVERY")) {
                throw fail(400, "Select a donation before requesting delivery.");
            }
            category = text(payload, "category", 60, true).toLowerCase(Locale.ROOT);
        }
        return new RequestInput(quantity, mode, donationId, category, dropLatitude, dropLongitude, dropAddress);
    }
}
