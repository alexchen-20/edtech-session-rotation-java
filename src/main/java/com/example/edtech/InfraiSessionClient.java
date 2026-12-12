package com.example.edtech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class InfraiSessionClient {
    private final HttpClient http;
    private final String apiKey;
    private final String baseUrl;

    public InfraiSessionClient(String apiKey, String baseUrl) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public String refresh(String refreshToken) throws IOException, InterruptedException {
        String idempotencyKey = "edtech-session-refresh-" + Integer.toHexString(refreshToken.hashCode());
        String body = "{\"refresh_token\":\"" + quote(refreshToken) + "\",\"idempotency_key\":\"" + quote(idempotencyKey) + "\"}";
        return post("/v1/auth/session/refresh", body, "auth.session.refresh");
    }

    public String revoke(String sessionId) throws IOException, InterruptedException {
        String idempotencyKey = "edtech-session-revoke-" + Integer.toHexString(sessionId.hashCode());
        String body = "{\"session_id\":\"" + quote(sessionId) + "\",\"idempotency_key\":\"" + quote(idempotencyKey) + "\"}";
        return post("/v1/auth/session/revoke/" + quotePath(sessionId), body, "auth.session.revoke");
    }

    private String post(String path, String body, String capability) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("X-Capability", capability)
                    .header("Idempotency-Key", "edtech-session-" + Integer.toHexString(body.hashCode()))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            boolean ok = isOk(envelope);
            String businessCode = errorCode(envelope);
            if (response.statusCode() == 429 && attempt < 4) {
                long retryAfter = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L);
                Thread.sleep(Math.min(8000L, retryAfter * 1000L));
                attempt++;
                continue;
            }
            if (!ok) {
                throw new InfraiBusinessException(businessCode, response.statusCode());
            }
            if (response.statusCode() >= 500) {
                throw new IOException("provider transport status " + response.statusCode());
            }
            return envelope;
        }
    }

    private static boolean isOk(String envelope) {
        Matcher matcher = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)").matcher(envelope);
        return matcher.find() && "true".equals(matcher.group(1));
    }

    private static String errorCode(String envelope) {
        Matcher matcher = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(envelope);
        return matcher.find() ? matcher.group(1) : "BUSINESS_REJECTION";
    }

    private static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String quotePath(String value) { return value.replaceAll("[^A-Za-z0-9_-]", ""); }

    public static final class InfraiBusinessException extends IOException {
        public final String code;
        public final int status;
        InfraiBusinessException(String code, int status) { super(code); this.code = code; this.status = status; }
    }
}
