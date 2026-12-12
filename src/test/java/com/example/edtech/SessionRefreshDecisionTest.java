package com.example.edtech;

import java.io.IOException;
import java.time.LocalDate;

public final class SessionRefreshDecisionTest {
    public static void main(String[] args) throws Exception {
        FakeClient fake = new FakeClient();
        EdtechSessionService service = new EdtechSessionService(fake);
        service.revoke("session-1");
        EdtechSessionService.LearnerReport report = service.rotate(
                "learner-1", "session-1", "refresh-1", LocalDate.of(2026, 12, 1));
        if (report.refreshed() || fake.refreshCalls != 0) throw new AssertionError("revoked session refreshed");
        System.out.println("PASS: revoked sessions do not refresh");
    }

    private static final class FakeClient extends InfraiSessionClient {
        int refreshCalls;
        FakeClient() { super("test-key", "http://127.0.0.1"); }
        @Override public String refresh(String token) { refreshCalls++; return "{\"ok\":true}"; }
        @Override public String revoke(String id) throws IOException { return "{\"ok\":true}"; }
    }
}
