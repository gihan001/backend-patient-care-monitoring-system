package com.pcms.visit;

import java.time.Instant;

public record DischargeVisitRequest(
        Instant dischargeDate
) {
}
