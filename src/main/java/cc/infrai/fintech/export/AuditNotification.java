package cc.infrai.fintech.export;

public record AuditNotification(
        String eventId,
        String action,
        String message
) {
}
