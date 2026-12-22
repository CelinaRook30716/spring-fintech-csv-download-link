package cc.infrai.fintech.export;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class PaymentExportService {

    public PaymentExportResult buildExport(List<PaymentEvent> events) {
        StringBuilder csv = new StringBuilder();
        csv.append("event_id,occurred_at,learner_account_id,course_id,event_type,amount,currency,export_status,audit_note\n");

        List<AuditNotification> notifications = new ArrayList<>();
        int exportedRows = 0;
        int heldRows = 0;

        for (PaymentEvent event : events) {
            if (event.riskLevel() == RiskLevel.HIGH || event.type() == PaymentEventType.TRANSFER_REVIEW) {
                heldRows++;
                notifications.add(new AuditNotification(
                        event.eventId(),
                        "HELD_FOR_REVIEW",
                        "Held from CSV export because the transfer needs manual review."
                ));
                continue;
            }

            String auditNote = switch (event.type()) {
                case PAYOUT_APPROVED -> "Approved payout included in export.";
                case CHARGEBACK -> "Chargeback included in export and marked for reconciliation.";
                case TRANSFER_REVIEW -> "Held from export.";
            };

            csv.append(joinCsv(
                    event.eventId(),
                    event.occurredAt().toString(),
                    event.learnerAccountId(),
                    event.courseId(),
                    event.type().name(),
                    event.amount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                    event.currency(),
                    "EXPORTED",
                    auditNote
            )).append("\n");

            exportedRows++;
            notifications.add(new AuditNotification(
                    event.eventId(),
                    "EXPORTED",
                    auditNote
            ));
        }

        return new PaymentExportResult(csv.toString(), exportedRows, heldRows, notifications);
    }

    private String joinCsv(String... columns) {
        return java.util.Arrays.stream(columns)
                .map(this::escape)
                .collect(Collectors.joining(","));
    }

    private String escape(String value) {
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
