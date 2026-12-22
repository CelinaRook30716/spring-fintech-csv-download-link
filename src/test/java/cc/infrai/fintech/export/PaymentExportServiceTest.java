package cc.infrai.fintech.export;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentExportServiceTest {

    @Test
    void highRiskTransferIsHeldOutOfCsvAndLoggedForReview() {
        PaymentExportService service = new PaymentExportService();

        List<PaymentEvent> events = List.of(
                new PaymentEvent("evt-100", Instant.parse("2026-01-10T09:15:00Z"), "learner-17", "course-ledger-1", PaymentEventType.PAYOUT_APPROVED, new BigDecimal("125.00"), "USD", RiskLevel.LOW, "Instructor payout"),
                new PaymentEvent("evt-101", Instant.parse("2026-01-10T10:00:00Z"), "learner-22", "course-ledger-2", PaymentEventType.CHARGEBACK, new BigDecimal("89.99"), "USD", RiskLevel.MEDIUM, "Chargeback"),
                new PaymentEvent("evt-102", Instant.parse("2026-01-10T11:20:00Z"), "learner-31", "course-ledger-9", PaymentEventType.TRANSFER_REVIEW, new BigDecimal("9000.00"), "USD", RiskLevel.HIGH, "Large transfer")
        );

        PaymentExportResult result = service.buildExport(events);

        assertEquals(2, result.exportedRowCount());
        assertEquals(1, result.heldEventCount());
        assertTrue(result.csvBody().contains("evt-100"));
        assertTrue(result.csvBody().contains("evt-101"));
        assertFalse(result.csvBody().contains("evt-102"));
        assertTrue(result.notifications().stream().anyMatch(n -> n.eventId().equals("evt-102") && n.action().equals("HELD_FOR_REVIEW")));
    }
}
