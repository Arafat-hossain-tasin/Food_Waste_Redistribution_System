package bd.khaodao;

final class DeliveryEstimate {
    private DeliveryEstimate() {
    }

    static long fee(double fromLat, double fromLng, double toLat, double toLng) {
        return Math.round(30 + distance(fromLat, fromLng, toLat, toLng) * 15);
    }

    static long minutes(double fromLat, double fromLng, double toLat, double toLng) {
        return Math.max(1, Math.round(distance(fromLat, fromLng, toLat, toLng) / 15 * 60));
    }

    private static double distance(double fromLat, double fromLng, double toLat, double toLng) {
        double latitude = Math.sin(Math.toRadians(toLat - fromLat) / 2);
        double longitude = Math.sin(Math.toRadians(toLng - fromLng) / 2);
        double haversine = Math.pow(latitude, 2)
            + Math.cos(Math.toRadians(fromLat)) * Math.cos(Math.toRadians(toLat)) * Math.pow(longitude, 2);
        return 6371 * 2 * Math.asin(Math.min(1, Math.sqrt(haversine)));
    }
}
