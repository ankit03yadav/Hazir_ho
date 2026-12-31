package com.employee.attendancesystem;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

/** Small in-memory sessions with idle expiry and a hard memory bound. */
public final class SessionStore {
    private static final long IDLE_MILLIS = 30L * 60 * 1000;
    private static final int MAX_SESSIONS = 10_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ConcurrentHashMap<String, Session> sessions = new ConcurrentHashMap<>();

    public Session find(String id) {
        if (id == null) return null;
        Session session = sessions.get(id);
        if (session == null) return null;
        if (System.currentTimeMillis() - session.lastSeen > IDLE_MILLIS) {
            sessions.remove(id, session);
            return null;
        }
        session.lastSeen = System.currentTimeMillis();
        return session;
    }

    public synchronized Session create(String email) {
        if (sessions.size() >= MAX_SESSIONS) {
            long now = System.currentTimeMillis();
            sessions.entrySet().removeIf(entry -> now - entry.getValue().lastSeen > IDLE_MILLIS);
        }
        if (sessions.size() >= MAX_SESSIONS) throw new IllegalStateException("Too many active sessions.");
        Session session = new Session(randomToken(), randomToken(), email);
        sessions.put(session.id, session);
        return session;
    }

    public Session createAnonymous() {
        return create(null);
    }

    public void remove(String id) {
        if (id != null) sessions.remove(id);
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static final class Session {
        private final String id;
        private final String csrfToken;
        private final String email;
        private volatile long lastSeen;

        private Session(String id, String csrfToken, String email) {
            this.id = id;
            this.csrfToken = csrfToken;
            this.email = email;
            this.lastSeen = System.currentTimeMillis();
        }

        public String csrfToken() { return csrfToken; }
        public String email() { return email; }
        public String id() { return id; }
    }
}
