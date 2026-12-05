package bd.khaodao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static bd.khaodao.RescueSupport.*;

@Service
class RequestService {
    private final JdbcTemplate db;
    private final RequestRepository requests;
    private final DonationRepository donations;

    RequestService(JdbcTemplate db, RequestRepository requests, DonationRepository donations) {
        this.db = db;
        this.requests = requests;
        this.donations = donations;
    }

    public List<Map<String, Object>> requests(String actor) {
        var account = user(db, actor);
        return requests.all().stream().filter(request -> canList(actor, account, request))
            .map(this::requestView).toList();
    }

    private boolean canList(String actor, Map<String, Object> account, FoodRequest request) {
        String actorRole = str(account, "role");
        return actorRole.equals("ADMIN") || involved(actor, request)
            || (actorRole.equals("RIDER") && yes(account, "verified") && !yes(account, "rejected")
                && request.mode().equals("DELIVERY") && request.status().equals("ALLOCATED")
                && request.rider() == null);
    }

    private boolean involved(String actor, FoodRequest request) {
        if (actor.equals(request.receiver()) || actor.equals(request.rider())) {
            return true;
        }
        return request.donationId() != null && actor.equals(str(donations.find(request.donationId()), "donor"));
    }

    private Map<String, Object> requestView(FoodRequest request) {
        var out = new LinkedHashMap<String, Object>();
        out.put("id", request.id());
        out.put("category", request.category());
        out.put("quantity", request.quantity());
        out.put("status", request.status());
        out.put("mode", request.mode());
        out.put("rider", request.rider());
        out.put("fee", request.fee());
        out.put("ngo", request.receiver());
        out.put("ngoName", user(db, request.receiver()).get("name"));
        out.put("feePayer", request.feePayer());
        out.put("dropLat", request.dropLatitude());
        out.put("dropLng", request.dropLongitude());
        out.put("dropAddress", request.dropAddress());
        if (request.donationId() != null) {
            var donation = donations.find(request.donationId());
            out.put("matchedFood", donation.get("name"));
            out.put("donor", donation.get("donor"));
            out.put("donorName", user(db, str(donation, "donor")).get("name"));
            out.put("pickAddress", donation.get("location"));
            out.put("pickLat", donation.get("lat"));
            out.put("pickLng", donation.get("lng"));
        }
        return out;
    }

    @Transactional
    public Map<String, Object> order(String actor, Map<String, Object> payload) {
        var account = user(db, actor);
        role(account, "NGO", "INDIVIDUAL");
        verified(account);
        lock(db);
        var input = RequestInput.read(payload);

        String category = input.category();
        String status = "PENDING";
        String payer = "RECEIVER";
        double fee = 0;
        if (input.donationId() != null) {
            var donation = donations.find(input.donationId());
            donations.reserve(donation, input.quantity());
            category = str(donation, "category");
            status = "ALLOCATED";
            if (input.mode().equals("DELIVERY")) {
                fee = DeliveryEstimate.fee(num(donation, "lat"), num(donation, "lng"),
                    input.dropLatitude(), input.dropLongitude());
                payer = yes(donation, "covers_delivery") ? "DONOR" : "RECEIVER";
            }
        }

        return requestView(requests.insert(new NewFoodRequest(actor, input.donationId(), category, input.quantity(),
            status, input.mode(), input.dropLatitude(), input.dropLongitude(), input.dropAddress(), fee, payer)));
    }

    @Transactional
    public Map<String, Object> action(String actor, long requestId, String action, Map<String, Object> payload) {
        lock(db);
        var account = user(db, actor);
        var request = requests.find(requestId);
        switch (action) {
            case "accept" -> accept(actor, account, request);
            case "pickup" -> pickup(actor, account, request);
            case "cancel" -> cancel(actor, account, request);
            case "complete" -> complete(actor, account, request);
            case "location" -> location(actor, account, request, payload);
            default -> { }
        }
        return Map.of("ok", true);
    }

    private void accept(String actor, Map<String, Object> account, FoodRequest request) {
        role(account, "RIDER");
        verified(account);
        if (!request.mode().equals("DELIVERY") || !request.status().equals("ALLOCATED")
            || request.rider() != null) {
            throw fail(409, "This delivery is no longer available.");
        }
        requests.assignRider(request.id(), actor);
    }

    private void pickup(String actor, Map<String, Object> account, FoodRequest request) {
        requireAssignedRider(actor, account, request);
        if (!request.status().equals("ALLOCATED")) {
            throw fail(409, "Cannot pick up this order.");
        }
        requests.updateStatus(request.id(), "ON_THE_WAY");
    }

    private void cancel(String actor, Map<String, Object> account, FoodRequest request) {
        if (!actor.equals(request.receiver()) && !str(account, "role").equals("ADMIN")) {
            throw fail(403, "Only the receiver or admin can cancel.");
        }
        if (!List.of("PENDING", "ALLOCATED").contains(request.status())) {
            throw fail(409, "Cannot cancel this order at this stage.");
        }
        if (request.donationId() != null) {
            donations.restore(request.donationId(), request.quantity());
        }
        requests.updateStatus(request.id(), "CANCELLED");
    }

    private void complete(String actor, Map<String, Object> account, FoodRequest request) {
        var donation = request.donationId() == null ? Map.<String, Object>of() : donations.find(request.donationId());
        if (request.mode().equals("DELIVERY")) {
            if (!actor.equals(request.rider())) {
                throw fail(403, "Only the assigned rider can complete delivery.");
            }
            verified(account);
            if (!request.status().equals("ON_THE_WAY")) {
                throw fail(409, "Pick up the order first.");
            }
        } else {
            if (!actor.equals(str(donation, "donor"))) {
                throw fail(403, "Only the donor can confirm handover.");
            }
            if (!request.status().equals("ALLOCATED")) {
                throw fail(409, "Order is not ready for handover.");
            }
        }
        requests.updateStatus(request.id(), "COMPLETED");
    }

    private void location(String actor, Map<String, Object> account, FoodRequest request,
                          Map<String, Object> payload) {
        requireAssignedRider(actor, account, request);
        if (!request.status().equals("ON_THE_WAY")) {
            throw fail(409, "Location can only be sent while delivering.");
        }
        double lat = number(payload, "lat", -90, 90);
        double lng = number(payload, "lng", -180, 180);
        requests.updateLocation(request.id(), lat, lng);
    }

    private void requireAssignedRider(String actor, Map<String, Object> account, FoodRequest request) {
        role(account, "RIDER");
        verified(account);
        if (!actor.equals(request.rider())) {
            throw fail(403, "You are not the assigned rider.");
        }
    }

    public Map<String, Object> track(String actor, long requestId) {
        var request = requests.find(requestId);
        if (!str(user(db, actor), "role").equals("ADMIN") && !involved(actor, request)) {
            throw fail(403, "This order is private.");
        }
        if (request.donationId() == null) {
            throw fail(409, "Waiting for food allocation.");
        }
        var donation = donations.find(request.donationId());
        var out = requestView(request);
        out.put("food", donation.get("name"));
        out.put("qty", request.quantity());
        out.put("pick", Map.of("lat", donation.get("lat"), "lng", donation.get("lng"),
            "address", donation.get("location")));
        if (request.dropLatitude() != null) {
            out.put("drop", Map.of("lat", request.dropLatitude(), "lng", request.dropLongitude(),
                "address", Objects.toString(request.dropAddress(), "")));
        }
        if (request.rider() != null) {
            var rider = user(db, request.rider());
            double lat = request.riderLatitude() == null ? num(donation, "lat") : request.riderLatitude();
            double lng = request.riderLongitude() == null ? num(donation, "lng") : request.riderLongitude();
            out.put("rider", Map.of("name", rider.get("name"), "phone", rider.get("phone"),
                "vehicle", str(rider, "vehicle"), "lat", lat, "lng", lng));
            if (request.dropLatitude() != null) {
                out.put("etaMin", DeliveryEstimate.minutes(lat, lng, request.dropLatitude(), request.dropLongitude()));
            }
        }
        return out;
    }
}
