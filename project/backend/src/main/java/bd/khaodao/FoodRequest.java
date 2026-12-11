package bd.khaodao;

import java.util.Map;

record FoodRequest(
    long id,
    String receiver,
    Long donationId,
    String category,
    double quantity,
    String status,
    String mode,
    Double dropLatitude,
    Double dropLongitude,
    String dropAddress,
    String rider,
    Double riderLatitude,
    Double riderLongitude,
    double fee,
    String feePayer
) {
    static FoodRequest from(Map<String, Object> row) {
        var donationId = (Number) row.get("donation_id");
        return new FoodRequest(
            ((Number) row.get("id")).longValue(),
            (String) row.get("receiver"),
            donationId == null ? null : donationId.longValue(),
            (String) row.get("category"),
            ((Number) row.get("quantity")).doubleValue(),
            (String) row.get("status"),
            (String) row.get("mode"),
            coordinate(row, "drop_lat"),
            coordinate(row, "drop_lng"),
            (String) row.get("drop_address"),
            (String) row.get("rider"),
            coordinate(row, "rider_lat"),
            coordinate(row, "rider_lng"),
            ((Number) row.get("fee")).doubleValue(),
            (String) row.get("fee_payer")
        );
    }

    private static Double coordinate(Map<String, Object> row, String column) {
        var value = (Number) row.get(column);
        return value == null ? null : value.doubleValue();
    }
}
