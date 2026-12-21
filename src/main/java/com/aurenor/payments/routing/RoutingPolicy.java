package com.aurenor.payments.routing;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Rail selection parameters, owned by Payments Operations and changed only through
 * a reviewed configuration change.
 *
 * @param bankRoutingNumber  Aurenor Bank's own ABA routing number; creditors here are book transfers
 * @param wireThreshold      USD amount at or above which a payment goes by Fedwire instead of ACH
 * @param sameDayAchLimit    Nacha per-payment limit for Same Day ACH ($1M; rising to $10M on 2027-09-17)
 * @param sameDayAchCutoff   internal cut-off for the last Same Day ACH window (FedACH deadline is 16:45 ET)
 * @param fedwireCutoff      internal cut-off for customer wires (Fedwire customer transfer deadline is 18:00 ET)
 * @param operatingZone      zone in which all cut-off times above are expressed
 */
public record RoutingPolicy(
        String bankRoutingNumber,
        BigDecimal wireThreshold,
        BigDecimal sameDayAchLimit,
        LocalTime sameDayAchCutoff,
        LocalTime fedwireCutoff,
        ZoneId operatingZone) {

    public static RoutingPolicy defaults() {
        return new RoutingPolicy(
                "152073419",
                new BigDecimal("250000.00"),
                new BigDecimal("1000000.00"),
                LocalTime.of(16, 15),
                LocalTime.of(17, 30),
                ZoneId.of("America/New_York"));
    }
}
