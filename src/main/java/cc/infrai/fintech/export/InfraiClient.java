package cc.infrai.fintech.export;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;

public final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public final StorageApi storage = new StorageApi();

    public InfraiClient(String apiKey) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), new ObjectMapper(), apiKey);
    }

    public InfraiClient(HttpClient httpClient, ObjectMapper objectMapper, String apiKey) {
        this.httpClient = Objects.requireNonNull(httpClient);
        this.objectMapper = Objects.requireNonNull(objectMapper);
        this.apiKey = Objects.requireNonNull(apiKey);
    }

    public final class StorageApi {
        public final BucketApi bucket = new BucketApi();
        public final ObjectApi object = new ObjectApi();
    }

    public final class BucketApi {
        public Map<String, Object> create(Map<String, Object> body) {
            return callJson("POST", "/v1/storage/bucket/create", body);
        }
    }

    public final class ObjectApi {
        public Map<String, Object> put(String bucket, String key, String contentType, String textBody) {
            String dataBase64 = Base64.getEncoder().encodeToString(textBody.getBytes(StandardCharsets.UTF_8));
            return callJson("PUT", "/v1/storage/object/put/" + bucket + "/" + key,
                    Map.of("content_type", contentType, "data_base64", dataBase64));
        }

        public Map<String, Object> presign(String bucket, String key, Map<String, Object> body) {
            return callJson("POST", "/v1/storage/object/presign/" + bucket + "/" + key, body);
        }
    }

    private Map<String, Object> callJson(String method, String path, Object body) {
        int attempts = 0;
        long backoffMillis = 500L;
        while (true) {
            attempts++;
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json");

                String requestBody = body == null ? "" : objectMapper.writeValueAsString(body);
                HttpRequest request = builder.method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(requestBody))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                JsonNode envelope = objectMapper.readTree(response.body());
                if (!envelope.path("ok").asBoolean(false)) {
                    JsonNode error = envelope.path("error");
                    String code = error.path("code").asText("UNKNOWN_ERROR");
                    String message = error.path("message").asText(code);
                    if (response.statusCode() == 429 && attempts < 4) {
                        long waitMillis = retryAfterMillis(response, backoffMillis);
                        sleep(waitMillis);
                        backoffMillis *= 2;
                        continue;
                    }
                    throw new InfraiException(code, message, response.statusCode());
                }
                return objectMapper.convertValue(envelope.path("data"), new TypeReference<>() {});
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                throw new RuntimeException("Infrai request failed", e);
            }
        }
    }

    private long retryAfterMillis(HttpResponse<String> response, long fallbackMillis) {
        return response.headers()
                .firstValue("Retry-After")
                .map(value -> {
                    try {
                        return Long.parseLong(value) * 1000L;
                    } catch (NumberFormatException ignored) {
                        return fallbackMillis;
                    }
                })
                .orElse(fallbackMillis);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }
}
