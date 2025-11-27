import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SessionManager {
    private final Map<String, Long> sessions = new HashMap<>();
    private final Map<String, Long> sessionTimes = new HashMap<>();
    private static final long SESSION_TIMEOUT = 30 * 60 * 1000; 

    public String createSession(Long userId) {
        String sessionId = UUID.randomUUID().toString();
        sessions.put(sessionId, userId);
        sessionTimes.put(sessionId, System.currentTimeMillis());
        return sessionId;
    }

    public Long getUserIdBySession(String sessionId) {
        if (sessionId == null) return null;
        
        Long timestamp = sessionTimes.get(sessionId);
        if (timestamp == null) return null;
        
        if (System.currentTimeMillis() - timestamp > SESSION_TIMEOUT) {
            removeSession(sessionId);
            return null;
        }
        
        sessionTimes.put(sessionId, System.currentTimeMillis());
        return sessions.get(sessionId);
    }

    public void removeSession(String sessionId) {
        sessions.remove(sessionId);
        sessionTimes.remove(sessionId);
    }
}