package cc.infrai.fintech.export;

import java.util.List;

public record ExportArtifact(
        String objectKey,
        String downloadUrl,
        List<AuditNotification> notifications,
        int exportedRowCount,
        int heldEventCount
) {
}
