package cc.infrai.fintech.export;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class PaymentExportExample {
    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnv();
        InfraiClient infrai = new InfraiClient(config.apiKey());
        PaymentExportService paymentExportService = new PaymentExportService();
        SignedDownloadService signedDownloadService = new SignedDownloadService(infrai, config);

        signedDownloadService.ensureBucket();

        List<PaymentEvent> events = List.of(
                new PaymentEvent("evt-100", Instant.parse("2026-01-10T09:15:00Z"), "learner-17", "course-ledger-1", PaymentEventType.PAYOUT_APPROVED, new BigDecimal("125.00"), "USD", RiskLevel.LOW, "Instructor payout for January"),
                new PaymentEvent("evt-101", Instant.parse("2026-01-10T10:00:00Z"), "learner-22", "course-ledger-2", PaymentEventType.CHARGEBACK, new BigDecimal("89.99"), "USD", RiskLevel.MEDIUM, "Chargeback from card dispute"),
                new PaymentEvent("evt-102", Instant.parse("2026-01-10T11:20:00Z"), "learner-31", "course-ledger-9", PaymentEventType.TRANSFER_REVIEW, new BigDecimal("9000.00"), "USD", RiskLevel.HIGH, "Large transfer needs review")
        );

        PaymentExportResult exportResult = paymentExportService.buildExport(events);
        ExportArtifact artifact = signedDownloadService.uploadAndSign(exportResult, "daily-payment-events", "batch-2026-01-10");

        System.out.println("Exported rows: " + artifact.exportedRowCount());
        System.out.println("Held events: " + artifact.heldEventCount());
        System.out.println("Object key: " + artifact.objectKey());
        System.out.println("Download URL: " + artifact.downloadUrl());
        System.out.println("Audit notifications:");
        for (AuditNotification notification : artifact.notifications()) {
            System.out.println("- [" + notification.action() + "] " + notification.eventId() + " :: " + notification.message());
        }
    }
}
