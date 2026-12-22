package cc.infrai.fintech.export;

import java.util.List;

public record PaymentExportResult(
        String csvBody,
        int exportedRowCount,
        int heldEventCount,
        List<AuditNotification> notifications
) {
}
