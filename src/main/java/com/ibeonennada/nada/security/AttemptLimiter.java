package com.ibeonennada.nada.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** 같은 키로 15분 안에 5번까지만 시도할 수 있게 한다. 성공하면 {@link #reset}으로 횟수를 지운다. */
@Component
public class AttemptLimiter {
    static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    /** 동시에 여러 번 요청해도 제한을 넘지 못하도록, 결과를 확인하기 전에 먼저 횟수를 센다. */
    public boolean tryAcquire(String key) {
        Instant now = clock.instant();
        windows.values().removeIf(window -> isExpired(window, now));
        Window current = windows.compute(key, (ignored, window) ->
                window == null || isExpired(window, now)
                        ? new Window(now, 1)
                        : new Window(window.startedAt, window.count + 1));
        return current.count <= MAX_ATTEMPTS;
    }

    public void reset(String key) {
        windows.remove(key);
    }

    private static boolean isExpired(Window window, Instant now) {
        return !now.isBefore(window.startedAt.plus(WINDOW));
    }

    private record Window(Instant startedAt, int count) {}
}
