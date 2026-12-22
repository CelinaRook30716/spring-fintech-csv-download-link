package cc.infrai.fintech.export;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

public final class SignedDownloadService {
    private final InfraiClient infrai;
    private final AppConfig config;

    public SignedDownloadService(InfraiClient infrai, AppConfig config) {
        this.infrai = infrai;
        this.config = config;
    }

    public void ensureBucket() {
        infrai.storage.bucket.create(Map.of("name", config.bucketName()));
    }

    public ExportArtifact uploadAndSign(PaymentExportResult exportResult, String reportName, String exportId) {
        String objectKey = config.exportPrefix() + "/" + LocalDate.now() + "/" + reportName + "-" + exportId + ".csv";
        infrai.storage.object.put(config.bucketName(), objectKey, "text/csv", exportResult.csvBody());

        String idempotencyKey = stableIdempotencyKey(exportId, objectKey);
        Map<String, Object> presigned = infrai.storage.object.presign(config.bucketName(), objectKey, Map.of(
                "op", "get",
                "expires_seconds", 900,
                "response_disposition", "attachment; filename=\"" + reportName + ".csv\"",
                "idempotency_key", idempotencyKey
        ));

        String downloadUrl = String.valueOf(presigned.get("url"));
        List<AuditNotification> withLinkNotice = new java.util.ArrayList<>(exportResult.notifications());
        withLinkNotice.add(new AuditNotification(
                exportId,
                "DOWNLOAD_LINK_READY",
                "CSV export uploaded and signed download link prepared for back-office retrieval."
        ));
        return new ExportArtifact(objectKey, downloadUrl, withLinkNotice, exportResult.exportedRowCount(), exportResult.heldEventCount());
    }

    private String stableIdempotencyKey(String exportId, String objectKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest((exportId + ":" + objectKey).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (Exception e) {
            throw new RuntimeException("Unable to build idempotency key", e);
        }
    }
}
