package com.example.edtech;

import java.io.IOException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

public final class EdtechSessionService {
    private final InfraiSessionClient client;
    private final Set<String> revokedSessions = new HashSet<>();

    public EdtechSessionService(InfraiSessionClient client) { this.client = client; }

    public LearnerReport rotate(String learnerId, String sessionId, String refreshToken, LocalDate deadline)
            throws IOException, InterruptedException {
        if (revokedSessions.contains(sessionId)) {
            return new LearnerReport(learnerId, deadline, false, "session revoked");
        }
        String envelope = client.refresh(refreshToken);
        return new LearnerReport(learnerId, deadline, true, envelope);
    }

    public void revoke(String sessionId) throws IOException, InterruptedException {
        client.revoke(sessionId);
        revokedSessions.add(sessionId);
    }

    public record LearnerReport(String learnerId, LocalDate deadline, boolean refreshed, String detail) {}
}
