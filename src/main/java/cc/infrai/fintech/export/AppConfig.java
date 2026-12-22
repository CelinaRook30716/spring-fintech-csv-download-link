package cc.infrai.fintech.export;

public final class AppConfig {
    private final String apiKey;
    private final String bucketName;
    private final String exportPrefix;

    private AppConfig(String apiKey, String bucketName, String exportPrefix) {
        this.apiKey = apiKey;
        this.bucketName = bucketName;
        this.exportPrefix = exportPrefix;
    }

    public static AppConfig fromEnv() {
        String apiKey = require("INFRAI_API_KEY");
        String bucketName = System.getenv().getOrDefault("EXPORT_BUCKET", "fintech-payment-exports-demo");
        String exportPrefix = System.getenv().getOrDefault("EXPORT_PREFIX", "exports/payment-reports");
        return new AppConfig(apiKey, bucketName, exportPrefix);
    }

    private static String require(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing environment variable: " + name);
        }
        return value;
    }

    public String apiKey() {
        return apiKey;
    }

    public String bucketName() {
        return bucketName;
    }

    public String exportPrefix() {
        return exportPrefix;
    }
}
