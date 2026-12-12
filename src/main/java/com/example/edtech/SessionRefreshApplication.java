package com.example.edtech;

import java.time.LocalDate;

public final class SessionRefreshApplication {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        InfraiSessionClient client = new InfraiSessionClient(key, "https://api.infrai.cc");
        EdtechSessionService service = new EdtechSessionService(client);
        EdtechSessionService.LearnerReport report = service.rotate(
                "learner-104", "session-104", "refresh-token-from-session-store", LocalDate.of(2026, 11, 30));
        System.out.println(report);
    }
}
