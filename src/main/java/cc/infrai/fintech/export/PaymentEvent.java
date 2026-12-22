package cc.infrai.fintech.export;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentEvent(
        String eventId,
        Instant occurredAt,
        String learnerAccountId,
        String courseId,
        PaymentEventType type,
        BigDecimal amount,
        String currency,
        RiskLevel riskLevel,
        String note
) {
}
