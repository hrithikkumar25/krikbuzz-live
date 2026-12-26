package live.krikbuzz.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatRateLimiter {

    private static final int MAX_MESSAGES = 5;
    private static final long WINDOW_SECONDS = 10;

    private final Map<Long, Deque<Instant>> userTimestamps = new ConcurrentHashMap<>();

    public boolean tryAcquire(Long userId) {
        return tryAcquire(userId, Instant.now());
    }

    public boolean tryAcquire(Long userId, Instant now) {
        Deque<Instant> queue = userTimestamps.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (queue) {
            Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.pollFirst();
            }
            if (queue.size() >= MAX_MESSAGES) {
                return false;
            }
            queue.addLast(now);
            return true;
        }
    }

    public void reset(Long userId) {
        userTimestamps.remove(userId);
    }
}
