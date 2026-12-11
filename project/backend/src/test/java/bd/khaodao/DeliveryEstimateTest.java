package bd.khaodao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeliveryEstimateTest {
    @Test
    void samePointUsesBaseFeeAndMinimumEta() {
        assertEquals(30, DeliveryEstimate.fee(23.78, 90.40, 23.78, 90.40));
        assertEquals(1, DeliveryEstimate.minutes(23.78, 90.40, 23.78, 90.40));
    }

    @Test
    void feeAndEtaUseTheExistingDistanceRates() {
        assertEquals(1698, DeliveryEstimate.fee(0, 0, 0, 1));
        assertEquals(445, DeliveryEstimate.minutes(0, 0, 0, 1));
    }
}
